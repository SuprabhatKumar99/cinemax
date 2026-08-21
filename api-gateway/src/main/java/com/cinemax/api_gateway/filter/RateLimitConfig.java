package com.cinemax.api_gateway.filter;

import org.springframework.cloud.gateway.filter.ratelimit.KeyResolver;
import org.springframework.cloud.gateway.filter.ratelimit.RedisRateLimiter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

import reactor.core.publisher.Mono;

/**
 * Rate limiting via Redis token bucket algorithm.
 *
 * Per-user limits (keyed on X-User-Id forwarded by JwtAuthenticationFilter):
 *   replenishRate  = tokens added per second
 *   burstCapacity  = max tokens in bucket (handles short bursts)
 *   requestedTokens = cost per request
 *
 * Applied per route in application.yml via:
 *   filters:
 *     - name: RequestRateLimiter
 *       args:
 *         redis-rate-limiter.replenishRate: 20
 *         redis-rate-limiter.burstCapacity: 50
 *         key-resolver: "#{@userKeyResolver}"
 */
@Configuration
public class RateLimitConfig {

    /**
     * Rate limit key: authenticated user ID.
     * Falls back to IP address for unauthenticated requests (public endpoints).
     */
    @Bean
    public KeyResolver userKeyResolver() {
        return exchange -> {
            String userId = exchange.getRequest().getHeaders().getFirst("X-User-Id");
            if (userId != null) {
                return Mono.just("user:" + userId);
            }
            // Fallback: IP-based limiting for public endpoints
            String ip = exchange.getRequest().getRemoteAddress() != null
                ? exchange.getRequest().getRemoteAddress().getAddress().getHostAddress()
                : "unknown";
            return Mono.just("ip:" + ip);
        };
    }

    /**
     * Default rate limiter config (overridden per route in application.yml).
     * 20 req/s steady, burst up to 50.
     */
    @Bean
    @Primary
    public RedisRateLimiter defaultRateLimiter() {
        return new RedisRateLimiter(20, 50, 1);
    }

    /**
     * Strict rate limiter for auth endpoints (prevent brute force).
     * 5 req/s steady, burst up to 10.
     */
    @Bean
    public RedisRateLimiter authRateLimiter() {
        return new RedisRateLimiter(5, 10, 1);
    }

    /**
     * Relaxed rate limiter for search (read-heavy, cached).
     * 50 req/s, burst up to 100.
     */
    @Bean
    public RedisRateLimiter searchRateLimiter() {
        return new RedisRateLimiter(50, 100, 1);
    }
}
