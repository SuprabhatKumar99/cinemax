package com.cinemax.auth_service.dto.response;

public record AuthResponse(
    String accessToken,
    String refreshToken,
    long expiresIn,       // seconds
    UserResponse user
) {}
