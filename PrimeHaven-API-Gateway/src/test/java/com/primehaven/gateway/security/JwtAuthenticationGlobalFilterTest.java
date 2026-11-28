package com.primehaven.gateway.security;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("API Gateway JwtAuthenticationGlobalFilter Unit Tests")
class JwtAuthenticationGlobalFilterTest {

    private static final String SECRET = "PrimeHavenSuperSecretKeyForJWTAuthentication2026SecureHMACSHA256";

    private JwtUtil jwtUtil;
    private JwtAuthenticationGlobalFilter filter;

    @BeforeEach
    void setUp() {
        jwtUtil = new JwtUtil(SECRET);
        filter = new JwtAuthenticationGlobalFilter(jwtUtil);
    }

    private String mintToken(String username, String role, long offsetMs) {
        return Jwts.builder()
                .subject(username)
                .claim("role", role)
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + offsetMs))
                .signWith(Keys.hmacShaKeyFor(SECRET.getBytes(StandardCharsets.UTF_8)))
                .compact();
    }

    @Test
    @DisplayName("allows public routes (/auth/**, GET /properties, /payments/**, /swagger-ui.html) without token")
    void allowsPublicEndpointsWithoutJwt() {
        for (MockServerHttpRequest req : new MockServerHttpRequest[]{
                MockServerHttpRequest.post("/auth/login").build(),
                MockServerHttpRequest.get("/properties").build(),
                MockServerHttpRequest.post("/payments/process").build(),
                MockServerHttpRequest.get("/swagger-ui.html").build(),
                MockServerHttpRequest.get("/actuator/health").build()
        }) {
            MockServerWebExchange exchange = MockServerWebExchange.from(req);
            AtomicReference<Boolean> chained = new AtomicReference<>(false);
            GatewayFilterChain chain = ex -> {
                chained.set(true);
                return Mono.empty();
            };

            filter.filter(exchange, chain).block();
            assertThat(chained.get()).as("Route %s should bypass JWT", req.getURI().getPath()).isTrue();
        }
    }

    @Test
    @DisplayName("rejects protected routes without token or with expired token returning 401 JSON contract")
    void rejectsUnauthenticatedOrExpiredProtectedRequests() {
        MockServerWebExchange missingAuth = MockServerWebExchange.from(
                MockServerHttpRequest.post("/properties").build());
        filter.filter(missingAuth, ex -> Mono.empty()).block();
        assertThat(missingAuth.getResponse().getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(missingAuth.getResponse().getBodyAsString().block()).contains("\"status\":401");

        String expiredToken = mintToken("sudheeshna", "ROLE_ADMIN", -5000);
        MockServerWebExchange expiredExchange = MockServerWebExchange.from(
                MockServerHttpRequest.get("/inquiries")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + expiredToken)
                        .build());
        filter.filter(expiredExchange, ex -> Mono.empty()).block();
        assertThat(expiredExchange.getResponse().getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    @DisplayName("propagates X-Auth-User-Username and X-Auth-User-Role headers on valid JWT")
    void enrichesHeadersForValidToken() {
        String validToken = mintToken("sudheeshna", "ROLE_ADMIN", 3600_000);
        MockServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.post("/properties")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + validToken)
                        .build());

        AtomicReference<ServerWebExchange> forwarded = new AtomicReference<>();
        filter.filter(exchange, ex -> {
            forwarded.set(ex);
            return Mono.empty();
        }).block();

        assertThat(forwarded.get()).isNotNull();
        assertThat(forwarded.get().getRequest().getHeaders().getFirst("X-Auth-User-Username")).isEqualTo("sudheeshna");
        assertThat(forwarded.get().getRequest().getHeaders().getFirst("X-Auth-User-Role")).isEqualTo("ROLE_ADMIN");
    }
}
