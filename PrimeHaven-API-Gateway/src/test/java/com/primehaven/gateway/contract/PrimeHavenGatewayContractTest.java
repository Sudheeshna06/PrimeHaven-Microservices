package com.primehaven.gateway.contract;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.cloud.gateway.route.RouteDefinition;
import org.springframework.cloud.gateway.route.RouteDefinitionLocator;
import org.springframework.http.MediaType;
import org.springframework.test.web.reactive.server.WebTestClient;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@DisplayName("API Gateway Contract, Routing & OpenAPI Integration Tests")
class PrimeHavenGatewayContractTest {

    @LocalServerPort
    private int port;

    @Autowired
    private RouteDefinitionLocator routeDefinitionLocator;

    private WebTestClient webTestClient;

    @BeforeEach
    void initClient() {
        this.webTestClient = WebTestClient.bindToServer()
                .baseUrl("http://localhost:" + port)
                .build();
    }

    @Test
    @DisplayName("registers all 5 downstream microservice routes via Eureka load balancer")
    void allMicroserviceRoutesAreConfigured() {
        List<RouteDefinition> routes = routeDefinitionLocator.getRouteDefinitions().collectList().block();
        assertThat(routes).isNotNull();
        assertThat(routes)
                .extracting(r -> r.getUri().toString())
                .contains(
                        "lb://PRIMEHAVEN-AUTH-SERVICE",
                        "lb://PRIMEHAVEN-PROPERTY-SERVICE",
                        "lb://PRIMEHAVEN-INQUIRY-SERVICE",
                        "lb://PRIMEHAVEN-VISIT-SERVICE",
                        "lb://PRIMEHAVEN-PAYMENT-SERVICE"
                );
    }

    @Test
    @DisplayName("serves Swagger UI HTML and OpenAPI 3.0 spec covering Auth, Properties, Inquiries, Visits & Payments")
    void servesSwaggerAndOpenApiContract() {
        webTestClient.get().uri("/swagger-ui.html")
                .exchange()
                .expectStatus().isOk()
                .expectHeader().contentTypeCompatibleWith(MediaType.TEXT_HTML)
                .expectBody(String.class)
                .value(html -> assertThat(html).contains("PrimeHaven Real Estate Microservices API"));

        webTestClient.get().uri("/v3/api-docs")
                .exchange()
                .expectStatus().isOk()
                .expectHeader().contentTypeCompatibleWith(MediaType.APPLICATION_JSON)
                .expectBody(String.class)
                .value(spec -> {
                    assertThat(spec).contains("\"/auth/login\"", "\"/auth/register\"", "\"/properties\"",
                            "\"/inquiries\"", "\"/inquiries/my\"", "\"/visits\"", "\"/visits/my\"",
                            "\"/visits/{id}/status\"", "\"/payments/process\"", "\"/payments/{id}\"",
                            "\"/payments/transaction/{transactionId}\"");
                    assertThat(spec).contains("\"format\": \"date\"");
                    assertThat(spec).contains("\"bearerAuth\"");
                });
    }

    @Test
    @DisplayName("blocks unauthenticated requests to protected Gateway paths with 401 JSON contract")
    void enforcesJwtSecurityAtGatewayBoundary() {
        webTestClient.post().uri("/properties")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue("{\"title\":\"Test\"}")
                .exchange()
                .expectStatus().isUnauthorized()
                .expectBody()
                .jsonPath("$.status").isEqualTo(401)
                .jsonPath("$.error").isEqualTo("Unauthorized");

        webTestClient.get().uri("/inquiries")
                .exchange()
                .expectStatus().isUnauthorized();

        webTestClient.get().uri("/visits")
                .exchange()
                .expectStatus().isUnauthorized();
    }
}
