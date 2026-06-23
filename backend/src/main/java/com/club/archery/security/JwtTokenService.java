package com.club.archery.security;

import com.club.archery.config.ApplicationProperties;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.UUID;
import javax.crypto.SecretKey;
import org.springframework.stereotype.Service;

@Service
public class JwtTokenService {

    private final ApplicationProperties applicationProperties;
    private final Clock clock;

    public JwtTokenService(ApplicationProperties applicationProperties, Clock clock) {
        this.applicationProperties = applicationProperties;
        this.clock = clock;
    }

    public String generateAccessToken(AuthenticatedMemberPrincipal principal) {
        Instant issuedAt = Instant.now(clock);
        Instant expiresAt = issuedAt.plus(Duration.ofMinutes(applicationProperties.getSecurity().getJwt().getAccessTokenMinutes()));

        return Jwts.builder()
                .subject(String.valueOf(principal.memberId()))
                .claim("email", principal.getUsername())
                .claim("roles", principal.getAuthorities().stream().map(authority -> authority.getAuthority()).toList())
                .claim("accountStatus", principal.accountStatus())
                .issuedAt(Date.from(issuedAt))
                .expiration(Date.from(expiresAt))
                .signWith(signingKey())
                .compact();
    }

    public Long extractMemberId(String token) {
        Claims claims = parseClaims(token);
        return Long.parseLong(claims.getSubject());
    }

    public long getAccessTokenExpiresInSeconds() {
        return Duration.ofMinutes(applicationProperties.getSecurity().getJwt().getAccessTokenMinutes()).toSeconds();
    }

    public Duration getRefreshTokenLifetime() {
        return Duration.ofDays(applicationProperties.getSecurity().getJwt().getRefreshTokenDays());
    }

    public String generateRefreshTokenValue() {
        return UUID.randomUUID().toString();
    }

    private Claims parseClaims(String token) {
        try {
            return Jwts.parser()
                    .verifyWith(signingKey())
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();
        } catch (JwtException | IllegalArgumentException exception) {
            throw new IllegalArgumentException("Invalid JWT token.", exception);
        }
    }

    private SecretKey signingKey() {
        return Keys.hmacShaKeyFor(sha256(applicationProperties.getSecurity().getJwt().getSecret()));
    }

    private byte[] sha256(String value) {
        try {
            return MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8));
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 algorithm is unavailable.", exception);
        }
    }
}
