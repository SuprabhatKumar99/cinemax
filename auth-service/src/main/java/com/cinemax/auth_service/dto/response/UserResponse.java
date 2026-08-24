package com.cinemax.auth_service.dto.response;

import java.util.UUID;

import com.cinemax.auth_service.entity.User;
import com.cinemax.auth_service.entity.enums.Role;

public record UserResponse(
    UUID id,
    String email,
    String name,
    String phone,
    Role role
) {
    public static UserResponse from(User user) {
        return new UserResponse(
            user.getId(),
            user.getEmail(),
            user.getName(),
            user.getPhone(),
            user.getRole()
        );
    }
}