package com.cinemax.auth_service.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.cinemax.auth_service.dto.request.LoginRequest;
import com.cinemax.auth_service.dto.request.RefreshTokenRequest;
import com.cinemax.auth_service.dto.request.RegisterRequest;
import com.cinemax.auth_service.dto.request.UpdateProfileRequest;
import com.cinemax.auth_service.dto.response.AuthResponse;
import com.cinemax.auth_service.dto.response.UserResponse;
import com.cinemax.auth_service.entity.User;
import com.cinemax.auth_service.entity.enums.AuthProvider;
import com.cinemax.auth_service.entity.enums.Role;
import com.cinemax.auth_service.repository.UserRepository;
import com.cinemax.auth_service.util.JwtUtil;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@RequiredArgsConstructor
@Slf4j
public class AuthService {

    private final UserRepository       userRepository;
    private final PasswordEncoder      passwordEncoder;
    private final JwtUtil              jwtUtil;
    private final AuthenticationManager authenticationManager;
    private final TokenBlacklistService blacklistService;

    @Value("${jwt.access-token-expiry-ms}")
    private long accessTokenExpiryMs;

    // ------------------------------------------------------------------ //
    //  Register
    // ------------------------------------------------------------------ //

    @Transactional
    public AuthResponse register(RegisterRequest req) {
        if (userRepository.existsByEmail(req.email())) {
            throw new IllegalArgumentException("Email already in use: " + req.email());
        }

        User user = User.builder()
            .email(req.email())
            .password(passwordEncoder.encode(req.password()))
            .name(req.name())
            .phone(req.phone())
            .role(Role.CUSTOMER)
            .provider(AuthProvider.LOCAL)
            .build();

        user = userRepository.save(user);
        log.info("New user registered: {}", user.getEmail());

        return buildAuthResponse(user);
    }

    // ------------------------------------------------------------------ //
    //  Login
    // ------------------------------------------------------------------ //

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest req) {
        Authentication auth = authenticationManager.authenticate(
            new UsernamePasswordAuthenticationToken(req.email(), req.password())
        );

        User user = (User) auth.getPrincipal();
        log.info("User logged in: {}", user.getEmail());
        return buildAuthResponse(user);
    }

    // ------------------------------------------------------------------ //
    //  Refresh access token
    // ------------------------------------------------------------------ //

    @Transactional(readOnly = true)
    public AuthResponse refresh(RefreshTokenRequest req) {
        String refreshToken = req.refreshToken();

        if (!jwtUtil.isValid(refreshToken) || !jwtUtil.isRefreshToken(refreshToken)) {
            throw new BadCredentialsException("Invalid or expired refresh token");
        }

        if (blacklistService.isRevoked(jwtUtil.extractJti(refreshToken))) {
            throw new BadCredentialsException("Refresh token has been revoked");
        }

        String userId = jwtUtil.extractSubject(refreshToken);
        User user = userRepository.findById(java.util.UUID.fromString(userId))
            .orElseThrow(() -> new BadCredentialsException("User not found"));

        // Rotate: revoke old refresh token, issue new pair
        blacklistService.revoke(jwtUtil.extractJti(refreshToken),
                                jwtUtil.extractExpiration(refreshToken));

        log.info("Tokens refreshed for user: {}", user.getEmail());
        return buildAuthResponse(user);
    }

    // ------------------------------------------------------------------ //
    //  Logout — revoke both tokens
    // ------------------------------------------------------------------ //

    @Transactional
    public void logout(String accessToken, String refreshToken) {
        if (jwtUtil.isValid(accessToken)) {
            blacklistService.revoke(
                jwtUtil.extractJti(accessToken),
                jwtUtil.extractExpiration(accessToken));
        }
        if (refreshToken != null && jwtUtil.isValid(refreshToken)) {
            blacklistService.revoke(
                jwtUtil.extractJti(refreshToken),
                jwtUtil.extractExpiration(refreshToken));
        }
    }

      // ------------------------------------------------------------------ //
    //  Profile
    // ------------------------------------------------------------------ //

    @Transactional
    public UserResponse updateProfile(User user, UpdateProfileRequest req) {
        user.setName(req.name().trim());
        user.setPhone(req.phone() != null && !req.phone().isBlank() ? req.phone().trim() : null);
        user = userRepository.save(user);
        log.info("Profile updated: {}", user.getEmail());
        return UserResponse.from(user);
    }


    // ------------------------------------------------------------------ //
    //  Helpers
    // ------------------------------------------------------------------ //

    private AuthResponse buildAuthResponse(User user) {
        return new AuthResponse(
            jwtUtil.generateAccessToken(user),
            jwtUtil.generateRefreshToken(user),
            accessTokenExpiryMs / 1000,
            UserResponse.from(user)
        );
    }
}
