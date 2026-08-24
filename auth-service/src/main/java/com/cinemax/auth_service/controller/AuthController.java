package com.cinemax.auth_service.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.cinemax.auth_service.dto.request.LoginRequest;
import com.cinemax.auth_service.dto.request.RefreshTokenRequest;
import com.cinemax.auth_service.dto.request.RegisterRequest;
import com.cinemax.auth_service.dto.request.UpdateProfileRequest;
import com.cinemax.auth_service.dto.response.AuthResponse;
import com.cinemax.auth_service.dto.response.MessageResponse;
import com.cinemax.auth_service.dto.response.UserResponse;
import com.cinemax.auth_service.entity.User;
import com.cinemax.auth_service.service.AuthService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    /**
     * POST /api/v1/auth/register
     * Open — no auth required.
     */
    @PostMapping("/register")
    public ResponseEntity<AuthResponse> register(@Valid @RequestBody RegisterRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED)
                             .body(authService.register(req));
    }

    /**
     * POST /api/v1/auth/login
     * Open — no auth required.
     */
    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest req) {
        return ResponseEntity.ok(authService.login(req));
    }

    /**
     * POST /api/v1/auth/refresh
     * Open — caller supplies refresh token in body.
     */
    @PostMapping("/refresh")
    public ResponseEntity<AuthResponse> refresh(@Valid @RequestBody RefreshTokenRequest req) {
        return ResponseEntity.ok(authService.refresh(req));
    }

    /**
     * POST /api/v1/auth/logout
     * Requires valid access token. Revokes both tokens.
     */
    @PostMapping("/logout")
    public ResponseEntity<MessageResponse> logout(
            @RequestHeader("Authorization") String bearerToken,
            @RequestBody(required = false) RefreshTokenRequest body) {

        String accessToken = extractBearerToken(bearerToken);
        String refreshToken = (body != null) ? body.refreshToken() : null;
        authService.logout(accessToken, refreshToken);
        return ResponseEntity.ok(new MessageResponse("Logged out successfully"));
    }

    /**
     * GET /api/v1/auth/me
     * Requires authentication — returns the current user profile.
     */
    @GetMapping("/me")
    public ResponseEntity<UserResponse> me(@AuthenticationPrincipal User user) {
        return ResponseEntity.ok(UserResponse.from(user));
    }

    /**
     * PUT /api/v1/auth/me
     * Requires authentication — updates the current customer profile.
     */
    @PutMapping("/me")
    public ResponseEntity<UserResponse> updateProfile(
            @AuthenticationPrincipal User user,
            @Valid @RequestBody UpdateProfileRequest req) {
        return ResponseEntity.ok(authService.updateProfile(user, req));
    }

    /**
     * GET /api/v1/auth/admin-test
     * Example of role-based access control via @PreAuthorize.
     */
    @GetMapping("/admin-test")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<MessageResponse> adminTest() {
        return ResponseEntity.ok(new MessageResponse("Admin access confirmed"));
    }

    // ------------------------------------------------------------------ //
    //  Helpers
    // ------------------------------------------------------------------ //

    private String extractBearerToken(String header) {
        if (StringUtils.hasText(header) && header.startsWith("Bearer ")) {
            return header.substring(7);
        }
        throw new IllegalArgumentException("Missing or malformed Authorization header");
    }
}
