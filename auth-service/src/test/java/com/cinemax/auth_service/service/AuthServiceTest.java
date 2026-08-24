package com.cinemax.auth_service.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Date;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import com.cinemax.auth_service.dto.request.LoginRequest;
import com.cinemax.auth_service.dto.request.RefreshTokenRequest;
import com.cinemax.auth_service.dto.request.RegisterRequest;
import com.cinemax.auth_service.dto.response.AuthResponse;
import com.cinemax.auth_service.entity.User;
import com.cinemax.auth_service.entity.enums.Role;
import com.cinemax.auth_service.repository.UserRepository;
import com.cinemax.auth_service.util.JwtUtil;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock UserRepository        userRepository;
    @Mock PasswordEncoder       passwordEncoder;
    @Mock JwtUtil               jwtUtil;
    @Mock AuthenticationManager authenticationManager;
    @Mock TokenBlacklistService blacklistService;

    @InjectMocks AuthService authService;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(authService, "accessTokenExpiryMs", 900_000L);
    }

    // ------------------------------------------------------------------ //
    //  register()
    // ------------------------------------------------------------------ //

    @Test
    @DisplayName("register: happy path returns tokens and user")
    void register_success() {
        var req = new RegisterRequest("alice@cinemax.com", "Pass1234!", "Alice", "9876543210");

        when(userRepository.existsByEmail(req.email())).thenReturn(false);
        when(passwordEncoder.encode(req.password())).thenReturn("hashed");

        User savedUser = User.builder()
            .id(UUID.randomUUID())
            .email(req.email())
            .name(req.name())
            .role(Role.CUSTOMER)
            .build();
        when(userRepository.save(any(User.class))).thenReturn(savedUser);
        when(jwtUtil.generateAccessToken(savedUser)).thenReturn("access-token");
        when(jwtUtil.generateRefreshToken(savedUser)).thenReturn("refresh-token");

        AuthResponse response = authService.register(req);

        assertThat(response.accessToken()).isEqualTo("access-token");
        assertThat(response.refreshToken()).isEqualTo("refresh-token");
        assertThat(response.user().email()).isEqualTo(req.email());
        assertThat(response.expiresIn()).isEqualTo(900L);

        verify(userRepository).save(argThat(u ->
            u.getEmail().equals(req.email()) && u.getPassword().equals("hashed")
        ));
    }

    @Test
    @DisplayName("register: duplicate email throws IllegalArgumentException")
    void register_duplicateEmail_throws() {
        var req = new RegisterRequest("alice@cinemax.com", "Pass1234!", "Alice", null);
        when(userRepository.existsByEmail(req.email())).thenReturn(true);

        assertThatThrownBy(() -> authService.register(req))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("already in use");

        verify(userRepository, never()).save(any());
    }

    // ------------------------------------------------------------------ //
    //  login()
    // ------------------------------------------------------------------ //

    @Test
    @DisplayName("login: valid credentials return auth response")
    void login_success() {
        var req = new LoginRequest("alice@cinemax.com", "Pass1234!");
        User user = User.builder()
            .id(UUID.randomUUID())
            .email(req.email())
            .name("Alice")
            .role(Role.CUSTOMER)
            .build();

        UsernamePasswordAuthenticationToken authToken =
            new UsernamePasswordAuthenticationToken(user, null, user.getAuthorities());

        when(authenticationManager.authenticate(any())).thenReturn(authToken);
        when(jwtUtil.generateAccessToken(user)).thenReturn("at");
        when(jwtUtil.generateRefreshToken(user)).thenReturn("rt");

        AuthResponse response = authService.login(req);

        assertThat(response.user().email()).isEqualTo("alice@cinemax.com");
        assertThat(response.accessToken()).isEqualTo("at");
    }

    @Test
    @DisplayName("login: bad credentials bubble up from AuthenticationManager")
    void login_badCredentials_throws() {
        var req = new LoginRequest("alice@cinemax.com", "wrong");
        when(authenticationManager.authenticate(any()))
            .thenThrow(new BadCredentialsException("bad"));

        assertThatThrownBy(() -> authService.login(req))
            .isInstanceOf(BadCredentialsException.class);
    }

    // ------------------------------------------------------------------ //
    //  refresh()
    // ------------------------------------------------------------------ //

    @Test
    @DisplayName("refresh: valid refresh token issues new token pair")
    void refresh_success() {
        UUID userId = UUID.randomUUID();
        String rt = "valid-refresh-token";
        String jti = "jti-123";

        when(jwtUtil.isValid(rt)).thenReturn(true);
        when(jwtUtil.isRefreshToken(rt)).thenReturn(true);
        when(jwtUtil.extractJti(rt)).thenReturn(jti);
        when(blacklistService.isRevoked(jti)).thenReturn(false);
        when(jwtUtil.extractSubject(rt)).thenReturn(userId.toString());
        when(jwtUtil.extractExpiration(rt)).thenReturn(new Date(System.currentTimeMillis() + 60_000));

        User user = User.builder().id(userId).email("alice@cinemax.com")
            .name("Alice").role(Role.CUSTOMER).build();
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(jwtUtil.generateAccessToken(user)).thenReturn("new-at");
        when(jwtUtil.generateRefreshToken(user)).thenReturn("new-rt");

        AuthResponse response = authService.refresh(new RefreshTokenRequest(rt));

        assertThat(response.accessToken()).isEqualTo("new-at");
        verify(blacklistService).revoke(eq(jti), any(Date.class)); // old token revoked
    }

    @Test
    @DisplayName("refresh: revoked refresh token throws BadCredentialsException")
    void refresh_revokedToken_throws() {
        String rt = "revoked-rt";
        when(jwtUtil.isValid(rt)).thenReturn(true);
        when(jwtUtil.isRefreshToken(rt)).thenReturn(true);
        when(jwtUtil.extractJti(rt)).thenReturn("jti-xyz");
        when(blacklistService.isRevoked("jti-xyz")).thenReturn(true);

        assertThatThrownBy(() -> authService.refresh(new RefreshTokenRequest(rt)))
            .isInstanceOf(BadCredentialsException.class)
            .hasMessageContaining("revoked");
    }

    // ------------------------------------------------------------------ //
    //  logout()
    // ------------------------------------------------------------------ //

    @Test
    @DisplayName("logout: both tokens are revoked")
    void logout_revokesTokens() {
        String at = "access-token";
        String rt = "refresh-token";
        Date atExp = new Date(System.currentTimeMillis() + 10_000);
        Date rtExp = new Date(System.currentTimeMillis() + 600_000);

        when(jwtUtil.isValid(at)).thenReturn(true);
        when(jwtUtil.isValid(rt)).thenReturn(true);
        when(jwtUtil.extractJti(at)).thenReturn("jti-at");
        when(jwtUtil.extractJti(rt)).thenReturn("jti-rt");
        when(jwtUtil.extractExpiration(at)).thenReturn(atExp);
        when(jwtUtil.extractExpiration(rt)).thenReturn(rtExp);

        authService.logout(at, rt);

        verify(blacklistService).revoke("jti-at", atExp);
        verify(blacklistService).revoke("jti-rt", rtExp);
    }
}
