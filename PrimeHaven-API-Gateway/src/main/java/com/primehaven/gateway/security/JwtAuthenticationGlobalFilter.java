package com.primehaven.gateway.security;

import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.nio.charset.StandardCharsets;

@Component
public class JwtAuthenticationGlobalFilter implements GlobalFilter, Ordered {

    private final JwtUtil jwtUtil;

    public JwtAuthenticationGlobalFilter(JwtUtil jwtUtil) {
        this.jwtUtil = jwtUtil;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        ServerHttpRequest request = exchange.getRequest();
        String path = request.getURI().getPath();
        HttpMethod method = request.getMethod();

        // 1. Explicitly public endpoints bypass authentication
        if (isPublicEndpoint(path, method)) {
            return chain.filter(exchange);
        }

        // 2. Protected endpoints require Authorization header
        String authHeader = request.getHeaders().getFirst(HttpHeaders.AUTHORIZATION);

        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            return onError(exchange, HttpStatus.UNAUTHORIZED, "Missing or invalid Authorization header. Bearer token required.");
        }

        String token = authHeader.substring(7);

        // 3. Validate token signature and expiration
        if (!jwtUtil.validateToken(token)) {
            return onError(exchange, HttpStatus.UNAUTHORIZED, "Invalid, expired, or tampered JWT access token.");
        }

        try {
            String username = jwtUtil.extractUsername(token);
            String role = jwtUtil.extractRole(token);

            // 4. Enrich downstream request with verified user identities
            ServerHttpRequest mutatedRequest = request.mutate()
                    .header("X-Auth-User-Username", username != null ? username : "")
                    .header("X-Auth-User-Role", role != null ? role : "")
                    .build();

            return chain.filter(exchange.mutate().request(mutatedRequest).build());
        } catch (Exception e) {
            return onError(exchange, HttpStatus.UNAUTHORIZED, "Error parsing JWT claims: " + e.getMessage());
        }
    }

    private boolean isPublicEndpoint(String path, HttpMethod method) {
        // Auth endpoints (register, login, validate)
        if (path.startsWith("/auth")) {
            return true;
        }
        // Swagger UI and OpenAPI docs (public)
        if (path.equals("/swagger-ui.html") || path.startsWith("/swagger-ui") || path.startsWith("/v3/api-docs") || path.startsWith("/webjars") || path.startsWith("/swagger-resources") || path.equals("/")) {
            return true;
        }
        // Viewing properties is public
        if (path.startsWith("/properties") && method == HttpMethod.GET) {
            return true;
        }
        // Actuator health & info
        if (path.startsWith("/actuator")) {
            return true;
        }
        // Payments endpoints can be tested publicly or with JWT
        if (path.startsWith("/payments")) {
            return true;
        }
        return false;
    }

    private Mono<Void> onError(ServerWebExchange exchange, HttpStatus status, String message) {
        ServerHttpResponse response = exchange.getResponse();
        response.setStatusCode(status);
        response.getHeaders().setContentType(MediaType.APPLICATION_JSON);

        String safeMessage = message == null ? "" : message.replace("\"", "\\\"");
        String json = String.format("{\"status\":%d,\"error\":\"%s\",\"message\":\"%s\"}",
                status.value(), status.getReasonPhrase(), safeMessage);
        DataBuffer buffer = response.bufferFactory().wrap(json.getBytes(StandardCharsets.UTF_8));
        return response.writeWith(Mono.just(buffer));
    }

    @Override
    public int getOrder() {
        return -100; // High precedence before routing
    }
}
