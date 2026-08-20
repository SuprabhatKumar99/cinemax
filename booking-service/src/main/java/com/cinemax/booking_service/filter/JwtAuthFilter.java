package com.cinemax.booking_service.filter;

import java.io.IOException;
import java.util.List;
import java.util.UUID;

import org.springframework.lang.NonNull;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import com.cinemax.booking_service.dto.UserPrincipal;
import com.cinemax.booking_service.service.TokenBlacklistService;
import com.cinemax.booking_service.util.JwtUtil;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class JwtAuthFilter extends OncePerRequestFilter {

    private final JwtUtil jwtUtil;
    private final TokenBlacklistService blacklistService;

    @Override
    protected void doFilterInternal(
        @NonNull HttpServletRequest request,
        @NonNull HttpServletResponse response,
        @NonNull FilterChain filterChain
    ) throws ServletException, IOException {

        String token = extractToken(request);

        if (token != null
                && jwtUtil.isValidAccessToken(token)
                && !blacklistService.isRevoked(jwtUtil.extractJti(token))) {

            String userId = jwtUtil.extractSubject(token);
            String email = jwtUtil.extractEmail(token);
            String role = jwtUtil.extractRole(token);

            if (StringUtils.hasText(userId) && StringUtils.hasText(email) && StringUtils.hasText(role)) {
                var authority = new SimpleGrantedAuthority("ROLE_" + role);

                // var authentication = new UsernamePasswordAuthenticationToken(
                //     userId,
                //     null,
                //     List.of(authority)
                // );
                var principal = new UserPrincipal(
                    UUID.fromString(userId),
                    email,
                    role
                );

                var authentication = new UsernamePasswordAuthenticationToken(
                    principal,
                    null,
                    List.of(authority)
                );


                SecurityContextHolder.getContext().setAuthentication(authentication);
            }
        }

        filterChain.doFilter(request, response);
    }

    private String extractToken(HttpServletRequest request) {
        String bearer = request.getHeader("Authorization");

        if (StringUtils.hasText(bearer) && bearer.startsWith("Bearer ")) {
            return bearer.substring(7);
        }

        return null;
    }
}

