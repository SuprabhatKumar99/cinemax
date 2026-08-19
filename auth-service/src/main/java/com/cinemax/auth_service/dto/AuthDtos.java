package com.cinemax.auth_service.dto;

import com.cinemax.auth_service.entity.User;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.UUID;

// ---- Request DTOs ----

public final class AuthDtos {

    private AuthDtos() {}

    public record RegisterRequest(
        @NotBlank @Email(message = "Invalid email")
        String email,

        @NotBlank @Size(min = 8, message = "Password must be at least 8 characters")
        String password,

        @NotBlank @Size(min = 2, max = 50)
        String name,

        @Size(min = 10, max = 15)
        String phone
    ) {}

    public record LoginRequest(
        @NotBlank @Email
        String email,

        @NotBlank
        String password
    ) {}

    public record RefreshTokenRequest(
        @NotBlank
        String refreshToken
    ) {}

    // ---- Response DTOs ----

    public record AuthResponse(
        String accessToken,
        String refreshToken,
        long expiresIn,       // seconds
        UserResponse user
    ) {}

    public record UserResponse(
        UUID id,
        String email,
        String name,
        String phone,
        User.Role role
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

    public record MessageResponse(String message) {}
}
