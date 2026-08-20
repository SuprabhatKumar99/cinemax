package com.cinemax.admin_service.service;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class TokenBlacklistService {

    private static final String PREFIX = "blacklist:jti:";

    private final StringRedisTemplate redisTemplate;

    public boolean isRevoked(String jti) {
        return jti != null && Boolean.TRUE.equals(
            redisTemplate.hasKey(PREFIX + jti)
        );
    }
}
