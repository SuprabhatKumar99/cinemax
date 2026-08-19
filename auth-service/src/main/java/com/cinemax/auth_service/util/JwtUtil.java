package com.cinemax.auth_service.util;

import com.cinemax.auth_service.entity.User;
import io.jsonwebtoken.*;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.util.Date;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;

@Component
@Slf4j
public class JwtUtil {

    @Value("${jwt.secret}")
    private String secret;

    @Value("${jwt.access-token-expiry-ms}")
    private long accessTokenExpiryMs;

    @Value("${jwt.refresh-token-expiry-ms}")
    private long refreshTokenExpiryMs;

    @Value("${jwt.issuer}")
    private String issuer;

    // ------------------------------------------------------------------ //
    //  Token generation
    // ------------------------------------------------------------------ //

    public String generateAccessToken(User user) {
        return buildToken(
            Map.of(
                "role",  user.getRole().name(),
                "email", user.getEmail(),
                "name",  user.getName()
            ),
            user.getId().toString(),
            accessTokenExpiryMs,
            "ACCESS"
        );
    }

    public String generateRefreshToken(User user) {
        return buildToken(
            Map.of(),                       // refresh tokens carry minimal claims
            user.getId().toString(),
            refreshTokenExpiryMs,
            "REFRESH"
        );
    }

    private String buildToken(Map<String, Object> extraClaims,
                               String subject,
                               long expiryMs,
                               String tokenType) {
        long now = System.currentTimeMillis();
        return Jwts.builder()
            .claims(extraClaims)
            .subject(subject)
            .issuer(issuer)
            .issuedAt(new Date(now))
            .expiration(new Date(now + expiryMs))
            .id(UUID.randomUUID().toString())   // jti — unique per token (for blacklisting)
            .claim("type", tokenType)
            .signWith(signingKey())
            .compact();
    }

    // ------------------------------------------------------------------ //
    //  Validation
    // ------------------------------------------------------------------ //

    public boolean isValid(String token) {
        try {
            parseClaims(token);
            return true;
        } catch (ExpiredJwtException e) {
            log.warn("JWT expired: {}", e.getMessage());
        } catch (UnsupportedJwtException e) {
            log.warn("JWT unsupported: {}", e.getMessage());
        } catch (MalformedJwtException e) {
            log.warn("JWT malformed: {}", e.getMessage());
        } catch (SecurityException e) {
            log.warn("JWT signature invalid: {}", e.getMessage());
        } catch (IllegalArgumentException e) {
            log.warn("JWT claims empty: {}", e.getMessage());
        }
        return false;
    }

    public boolean isAccessToken(String token) {
        return "ACCESS".equals(extractClaim(token, c -> c.get("type", String.class)));
    }

    public boolean isRefreshToken(String token) {
        return "REFRESH".equals(extractClaim(token, c -> c.get("type", String.class)));
    }

    // ------------------------------------------------------------------ //
    //  Claims extraction
    // ------------------------------------------------------------------ //

    public String extractSubject(String token) {
        return extractClaim(token, Claims::getSubject);
    }

    public String extractJti(String token) {
        return extractClaim(token, Claims::getId);
    }

    public Date extractExpiration(String token) {
        return extractClaim(token, Claims::getExpiration);
    }

    public <T> T extractClaim(String token, Function<Claims, T> resolver) {
        return resolver.apply(parseClaims(token));
    }

    // ------------------------------------------------------------------ //
    //  Internals
    // ------------------------------------------------------------------ //

    private Claims parseClaims(String token) {
        return Jwts.parser()
            .verifyWith(signingKey())
            .build()
            .parseSignedClaims(token)
            .getPayload();
    }

    private SecretKey signingKey() {
        return Keys.hmacShaKeyFor(Decoders.BASE64.decode(secret));
    }
}
