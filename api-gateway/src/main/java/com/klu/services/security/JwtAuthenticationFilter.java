package com.klu.services.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.nio.charset.StandardCharsets;
import java.security.Key;

@Component
public class JwtAuthenticationFilter implements GlobalFilter, Ordered {

    @Value("${jwt.secret}")
    private String secret;

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        ServerHttpRequest request = exchange.getRequest();
        if ("OPTIONS".equalsIgnoreCase(request.getMethod().name())) {
            return chain.filter(exchange);
        }
        String path = request.getURI().getPath();
        String method = request.getMethod().name();

        if (isPublicEndpoint(path, method)) {
            return chain.filter(exchange);
        }

        if (!request.getHeaders().containsKey(HttpHeaders.AUTHORIZATION)) {
            return onError(exchange, "Missing Authorization Header", HttpStatus.UNAUTHORIZED);
        }

        String authHeader = request.getHeaders().getFirst(HttpHeaders.AUTHORIZATION);
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            return onError(exchange, "Invalid Authorization Header Format", HttpStatus.UNAUTHORIZED);
        }

        String token = authHeader.substring(7);
        Claims claims;
        try {
            Key key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
            claims = Jwts.parserBuilder()
                    .setSigningKey(key)
                    .build()
                    .parseClaimsJws(token)
                    .getBody();
        } catch (io.jsonwebtoken.JwtException | IllegalArgumentException e) {
            return onError(exchange, "Invalid or expired JWT token", HttpStatus.UNAUTHORIZED);
        }

        String role = claims.get("role", String.class);
        String username = claims.getSubject();
        if (!"ROLE_RECRUITER".equals(role) && !"ROLE_CANDIDATE".equals(role)) {
            return onError(exchange, "Token does not contain a supported role", HttpStatus.FORBIDDEN);
        }

        if (isRecruiterOnlyEndpoint(path, method) && !"ROLE_RECRUITER".equalsIgnoreCase(role)) {
            return onError(exchange, "Access Denied: ROLE_RECRUITER permission required", HttpStatus.FORBIDDEN);
        }

        if (isCandidateOnlyEndpoint(path, method) && !"ROLE_CANDIDATE".equalsIgnoreCase(role)) {
            return onError(exchange, "Access Denied: ROLE_CANDIDATE permission required", HttpStatus.FORBIDDEN);
        }

        ServerHttpRequest modifiedRequest = request.mutate()
                .headers(httpHeaders -> {
                    httpHeaders.remove("X-Auth-User");
                    httpHeaders.remove("X-Auth-Role");
                })
                .header("X-Auth-User", username != null ? username : "")
                .header("X-Auth-Role", role != null ? role : "")
                .build();

        return chain.filter(exchange.mutate().request(modifiedRequest).build());
    }

    private boolean isRecruiterOnlyEndpoint(String path, String method) {
        if (isPath(path, "/jobs") && ("POST".equalsIgnoreCase(method) || "PUT".equalsIgnoreCase(method) || "DELETE".equalsIgnoreCase(method))) {
            return true;
        }
        if (isPath(path, "/applications") && path.endsWith("/status") && "PUT".equalsIgnoreCase(method)) {
            return true;
        }
        if (isPath(path, "/recruitments")) {
            return true;
        }
        if (isPath(path, "/student")) {
            return true;
        }
        return false;
    }

    private boolean isCandidateOnlyEndpoint(String path, String method) {
        if ("/applications".equals(path) && "POST".equalsIgnoreCase(method)) {
            return true;
        }
        return false;
    }

    private boolean isPublicEndpoint(String path, String method) {
        return "POST".equalsIgnoreCase(method)
                && ("/auth/login".equals(path) || "/auth/register".equals(path));
    }

    private boolean isPath(String path, String basePath) {
        return path.equals(basePath) || path.startsWith(basePath + "/");
    }

    private Mono<Void> onError(ServerWebExchange exchange, String err, HttpStatus httpStatus) {
        ServerHttpResponse response = exchange.getResponse();
        response.setStatusCode(httpStatus);
        response.getHeaders().add("Content-Type", "application/json");
        String body = String.format(
                "{\"timestamp\": \"%s\", \"status\": %d, \"error\": \"%s\", \"message\": \"%s\", \"path\": \"%s\"}",
                java.time.Instant.now().toString(),
                httpStatus.value(),
                httpStatus.getReasonPhrase(),
                escapeJson(err),
                escapeJson(exchange.getRequest().getURI().getPath())
        );
        return response.writeWith(Mono.just(response.bufferFactory().wrap(body.getBytes(StandardCharsets.UTF_8))));
    }

    private String escapeJson(String value) {
        return value.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\r", "\\r")
                .replace("\n", "\\n");
    }

    @Override
    public int getOrder() {
        return -1;
    }
}
