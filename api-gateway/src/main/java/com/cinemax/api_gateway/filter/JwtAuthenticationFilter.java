package com.cinemax.api_gateway.filter;

import java.util.List;

import javax.crypto.SecretKey;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.util.AntPathMatcher;
import org.springframework.util.StringUtils;
import org.springframework.web.server.ServerWebExchange;

import io.jsonwebtoken.*;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import lombok.extern.slf4j.Slf4j;
import reactor.core.publisher.Mono;

/**
 * Global JWT authentication filter applied to every route.
 * Public endpoints are whitelisted via OPEN_PATHS.
 *
 * On success, extracts userId, email, and role from claims
 * and forwards them as X-User-* headers to downstream services.
 * This way downstream services never need to re-validate the JWT —
 * they just read the forwarded headers.
 */
@Component
@Slf4j
public class JwtAuthenticationFilter implements GlobalFilter, Ordered {

    @Value("${jwt.secret}")
    private String jwtSecret;

    private static final AntPathMatcher PATH_MATCHER = new AntPathMatcher();

    // Paths that do NOT require a JWT
    private static final List<String> OPEN_PATHS = List.of(
        "/api/v1/auth/register",
        "/api/v1/auth/login",
        "/api/v1/auth/refresh",
        "/api/v1/movies",
        "/api/v1/movies/**",
        "/actuator/**",
        "/v3/api-docs/**",
        "/swagger-ui/**",
        "/api/v1/webhooks/**"          // Razorpay webhook — verified by HMAC, not JWT
    );

    @Override
    public int getOrder() {
        return -100;    // run before all route filters
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        ServerHttpRequest request = exchange.getRequest();
        String path = request.getPath().value();

        // Skip auth for public paths
        if (isOpenPath(path)) {
            return chain.filter(exchange);
        }

        String authHeader = request.getHeaders().getFirst(HttpHeaders.AUTHORIZATION);
        if (!StringUtils.hasText(authHeader) || !authHeader.startsWith("Bearer ")) {
            return unauthorized(exchange, "Missing Authorization header");
        }

        String token = authHeader.substring(7);

        try {
            Claims claims = parseClaims(token);

            // Reject non-access tokens (refresh tokens must not be used for API calls)
            if (!"ACCESS".equals(claims.get("type", String.class))) {
                return unauthorized(exchange, "Invalid token type");
            }

            // Forward user context as headers to downstream services
            // Downstream services trust these headers — they originate from the gateway
            ServerHttpRequest mutatedRequest = request.mutate()
                .header("X-User-Id",    claims.getSubject())
                .header("X-User-Email", claims.get("email", String.class))
                .header("X-User-Role",  claims.get("role",  String.class))
                .header("X-Token-Jti",  claims.getId())
                .build();

            return chain.filter(exchange.mutate().request(mutatedRequest).build());

        } catch (ExpiredJwtException e) {
            log.warn("Expired JWT for path: {}", path);
            return unauthorized(exchange, "Token has expired");
        } catch (JwtException e) {
            log.warn("Invalid JWT for path {}: {}", path, e.getMessage());
            return unauthorized(exchange, "Invalid token");
        }
    }

    // ------------------------------------------------------------------ //

    private boolean isOpenPath(String path) {
        return OPEN_PATHS.stream()
            .anyMatch(pattern -> PATH_MATCHER.match(pattern, path));
    }

    private Claims parseClaims(String token) {
        return Jwts.parser()
            .verifyWith(signingKey())
            .build()
            .parseSignedClaims(token)
            .getPayload();
    }

    private SecretKey signingKey() {
        return Keys.hmacShaKeyFor(Decoders.BASE64.decode(jwtSecret));
    }

    private Mono<Void> unauthorized(ServerWebExchange exchange, String message) {
        ServerHttpResponse response = exchange.getResponse();
        response.setStatusCode(HttpStatus.UNAUTHORIZED);
        response.getHeaders().add(HttpHeaders.CONTENT_TYPE, "application/json");
        var body = response.bufferFactory()
            .wrap(("{\"error\":\"" + message + "\"}").getBytes());
        return response.writeWith(Mono.just(body));
    }
}
