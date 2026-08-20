package com.cinemax.admin_service.dto;

import java.util.UUID;

public record UserPrincipal(UUID userId, String email, String role) {}
