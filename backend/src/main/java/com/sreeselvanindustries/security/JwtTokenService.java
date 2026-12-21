package com.sreeselvanindustries.security;

import com.sreeselvanindustries.config.AppProperties;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.Date;
import java.util.HexFormat;
import java.util.Optional;
import java.util.UUID;
import javax.crypto.SecretKey;
import org.springframework.stereotype.Service;

@Service
public class JwtTokenService {

    private final SecretKey signingKey;
    private final long accessExpirationMs;
    private final long refreshExpirationMs;
    private final SecureRandom secureRandom = new SecureRandom();

    public JwtTokenService(AppProperties appProperties) {
        String configuredSecret = appProperties.security().jwt().secret();
        byte[] keyBytes = configuredSecret.getBytes(StandardCharsets.UTF_8);
        if (keyBytes.length < 32) {
            keyBytes = sha256Bytes(keyBytes);
        }
        this.signingKey = Keys.hmacShaKeyFor(keyBytes);
        this.accessExpirationMs = appProperties.security().jwt().accessExpirationMs();
        this.refreshExpirationMs = appProperties.security().jwt().refreshExpirationMs();
    }

    public String generateAccessToken(SecurityUserPrincipal principal) {
        Instant now = Instant.now();
        Instant expiry = now.plusMillis(accessExpirationMs);

        var builder = Jwts.builder()
                .subject(principal.getUserId().toString())
                .claim("userType", principal.getUserType().name())
                .claim("roles", principal.getRoleCodes())
                .issuedAt(Date.from(now))
                .expiration(Date.from(expiry))
                .signWith(signingKey);

        if (principal.getCustomerId() != null) {
            builder.claim("customerId", principal.getCustomerId().toString());
        }
        if (principal.getEmployeeId() != null) {
            builder.claim("employeeId", principal.getEmployeeId().toString());
        }
        return builder.compact();
    }

    public Optional<UUID> parseUserIdFromAccessToken(String token) {
        try {
            Claims claims = Jwts.parser()
                    .verifyWith(signingKey)
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();
            return Optional.of(UUID.fromString(claims.getSubject()));
        } catch (JwtException | IllegalArgumentException ex) {
            return Optional.empty();
        }
    }

    public String generateOpaqueRefreshToken() {
        byte[] randomBytes = new byte[48];
        secureRandom.nextBytes(randomBytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(randomBytes);
    }

    public String hashToken(String rawToken) {
        return HexFormat.of().formatHex(sha256Bytes(rawToken.getBytes(StandardCharsets.UTF_8)));
    }

    public long getAccessExpirationSeconds() {
        return accessExpirationMs / 1000L;
    }

    public Instant calculateRefreshExpiry() {
        return Instant.now().plusMillis(refreshExpirationMs);
    }

    private static byte[] sha256Bytes(byte[] input) {
        try {
            return MessageDigest.getInstance("SHA-256").digest(input);
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 unavailable", ex);
        }
    }
}
