package com.cinemax.auth_service.service;

import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.Date;

/**
 * Stores revoked JTIs (JWT IDs) in Redis until the token's natural expiry.
 * Keeps Redis lean — entries self-expire so no cleanup job needed.
 */
@Service
@RequiredArgsConstructor
public class TokenBlacklistService {

    private static final String PREFIX = "blacklist:jti:";

    private final StringRedisTemplate redisTemplate;

    /**
     * Revoke a token by its JTI. The key lives in Redis until the token's
     * own expiry so we never reject a token that would have expired anyway.
     */
    public void revoke(String jti, Date expiration) {
        long ttlMs = expiration.getTime() - System.currentTimeMillis();
        if (ttlMs > 0) {
            redisTemplate.opsForValue()
                .set(PREFIX + jti, "1", Duration.ofMillis(ttlMs));
        }
    }

    public boolean isRevoked(String jti) {
        return Boolean.TRUE.equals(redisTemplate.hasKey(PREFIX + jti));
    }
}
