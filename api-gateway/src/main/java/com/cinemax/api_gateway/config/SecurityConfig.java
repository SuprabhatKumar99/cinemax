package com.cinemax.api_gateway.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.web.server.SecurityWebFilterChain;
import org.springframework.security.web.server.authentication.HttpStatusServerEntryPoint;
import org.springframework.security.web.server.authorization.HttpStatusServerAccessDeniedHandler;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.reactive.CorsConfigurationSource;
import org.springframework.web.cors.reactive.UrlBasedCorsConfigurationSource;

import java.util.List;

/**
 * Reactive Spring Security configuration for the API Gateway.
 *
 * Responsibilities:
 *  - Disable CSRF (stateless API — JWT handles auth)
 *  - Disable Spring Security's default basic-auth (we use JWT via JwtAuthenticationFilter)
 *  - Permit all paths — actual JWT validation is done by JwtAuthenticationFilter (GlobalFilter)
 *    which runs at order -100 before any route filter. Spring Security here is only used to:
 *      a) disable auto-config that would otherwise require basic auth on /actuator
 *      b) return 401/403 JSON instead of HTML redirects
 *      c) set CORS headers via the reactive CorsConfigurationSource
 *
 * Why permitAll()?
 *  Spring Cloud Gateway's GlobalFilter (JwtAuthenticationFilter) already handles auth at
 *  the routing layer. Duplicating path rules here would create two sources of truth.
 *  The JWT filter rejects unauthenticated requests by returning 401 directly — Spring
 *  Security does not need to enforce path rules.
 */
@Configuration
@EnableWebFluxSecurity
public class SecurityConfig {

    @Bean
    public SecurityWebFilterChain springSecurityFilterChain(ServerHttpSecurity http) {
        return http
            // ── CSRF: disabled — JWT tokens are not vulnerable to CSRF ───────
            .csrf(ServerHttpSecurity.CsrfSpec::disable)

            // ── HTTP Basic: disabled — we use Bearer JWT ──────────────────────
            .httpBasic(ServerHttpSecurity.HttpBasicSpec::disable)

            // ── Form login: disabled ──────────────────────────────────────────
            .formLogin(ServerHttpSecurity.FormLoginSpec::disable)

            // ── CORS: handled by CorsConfigurationSource bean below ───────────
            .cors(cors -> cors.configurationSource(corsConfigurationSource()))

            // ── Authorization: permitAll — JwtAuthenticationFilter does auth ──
            // Actuator, /fallback, all API paths — nothing blocked at Spring Security layer.
            // JwtAuthenticationFilter at order -100 already rejects invalid/missing tokens
            // for protected paths and returns 401 JSON before the request reaches here.
            .authorizeExchange(exchange -> exchange
                .pathMatchers(HttpMethod.OPTIONS).permitAll()      // preflight always passes
                .pathMatchers("/actuator/**").permitAll()           // health checks — no auth
                .pathMatchers("/fallback/**").permitAll()           // circuit breaker fallback
                .pathMatchers("/api/v1/auth/**").permitAll()        // public auth endpoints
                .pathMatchers(HttpMethod.GET, "/api/v1/movies/**").permitAll()  // public movie browse
                .pathMatchers(HttpMethod.GET, "/api/v1/shows/**").permitAll()   // public show listing
                .pathMatchers(HttpMethod.GET, "/api/v1/public/shows/**").permitAll() // public show API
                .pathMatchers("/api/v1/webhooks/**").permitAll()    // Razorpay webhooks — HMAC verified
                .anyExchange().permitAll()                          // JWT filter handles remaining auth
            )

            // ── Custom error responses: JSON instead of HTML ──────────────────
            .exceptionHandling(ex -> ex
                // 401 — return JSON {error: "Unauthorized"} not redirect to /login
                .authenticationEntryPoint(
                    new HttpStatusServerEntryPoint(HttpStatus.UNAUTHORIZED))
                // 403 — return 403 JSON not HTML
                .accessDeniedHandler(
                    new HttpStatusServerAccessDeniedHandler(HttpStatus.FORBIDDEN))
            )

            .build();
    }

    /**
     * Reactive CORS configuration source.
     *
     * Replaces the CorsWebFilter bean approach in ApiGatewayApplication.java.
     * Using CorsConfigurationSource with Spring Security's .cors() is the correct
     * reactive approach — it integrates with the security filter chain and handles
     * preflight OPTIONS requests before they reach the JWT filter.
     *
     * Remove the CorsWebFilter @Bean from ApiGatewayApplication.java when using this.
     */
    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration config = new CorsConfiguration();

        config.setAllowedOrigins(List.of(
            "http://localhost:4200",           // Angular dev server
            "http://localhost",                // Angular in Docker (port 80)
            "http://localhost:80",
            "${CORS_ALLOWED_ORIGIN:https://cinemax.example.com}"  // prod domain via env var
        ));

        config.setAllowedMethods(List.of(
            "GET", "POST", "PUT", "DELETE", "OPTIONS", "PATCH"
        ));

        config.setAllowedHeaders(List.of(
            "Authorization",
            "Content-Type",
            "Accept",
            "X-Requested-With",
            "Cache-Control",
            "X-User-Id",        // forwarded by gateway to downstream
            "X-User-Role",
            "X-User-Email"
        ));

        config.setExposedHeaders(List.of(
            "Authorization",
            "X-Gateway"
        ));

        config.setAllowCredentials(true);
        config.setMaxAge(3600L);   // preflight cache: 1 hour

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return source;
    }
}
