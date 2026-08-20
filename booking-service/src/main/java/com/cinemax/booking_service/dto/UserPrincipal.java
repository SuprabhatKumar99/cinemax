package com.cinemax.booking_service.dto;

import java.util.UUID;

public record UserPrincipal(UUID userId, String email, String role) {}
