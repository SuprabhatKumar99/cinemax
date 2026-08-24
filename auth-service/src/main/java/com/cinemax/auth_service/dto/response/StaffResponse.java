package com.cinemax.auth_service.dto.response;

import java.time.Instant;
import java.util.UUID;

import com.cinemax.auth_service.entity.User;
import com.cinemax.auth_service.entity.enums.Role;

public record StaffResponse(
    UUID id,
    String email,
    String name,
    String phone,
    Role role,
    boolean enabled,
    Instant createdAt,
    Instant updatedAt
) {
    public static StaffResponse from(User user) {
        return new StaffResponse(
            user.getId(),
            user.getEmail(),
            user.getName(),
            user.getPhone(),
            user.getRole(),
            user.isEnabled(),
            user.getCreatedAt(),
            user.getUpdatedAt()
        );
    }
}
