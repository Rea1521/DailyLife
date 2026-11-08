package com.dailylife.auth;

import com.dailylife.config.AppProperties;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.util.Date;
import java.util.Optional;
import java.util.UUID;
import javax.crypto.SecretKey;
import org.springframework.stereotype.Service;

/** Issues and verifies short-lived access tokens (HS256; claims sub, iat, exp, jti only). */
@Service
public class JwtService {

    private final SecretKey key;
    private final AppProperties.Security props;
    private final Clock clock;

    public JwtService(AppProperties appProperties, Clock clock) {
        this.props = appProperties.security();
        this.clock = clock;
        byte[] secret = props.jwtSecret().getBytes(StandardCharsets.UTF_8);
        if (secret.length < 32) {
            throw new IllegalStateException("JWT_SECRET must be at least 32 bytes (256 bits).");
        }
        this.key = Keys.hmacShaKeyFor(secret);
    }

    public String issue(UUID userId) {
        Instant now = clock.instant();
        return Jwts.builder()
                .subject(userId.toString())
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plus(props.accessTokenTtl())))
                .id(UUID.randomUUID().toString())
                .signWith(key)
                .compact();
    }

    public long expiresInSeconds() {
        return props.accessTokenTtl().toSeconds();
    }

    /** The user ID if the token is valid and unexpired; empty otherwise. */
    public Optional<UUID> verify(String token) {
        try {
            String sub = Jwts.parser()
                    .verifyWith(key)
                    .clock(() -> Date.from(clock.instant()))
                    .build()
                    .parseSignedClaims(token)
                    .getPayload()
                    .getSubject();
            return Optional.of(UUID.fromString(sub));
        } catch (JwtException | IllegalArgumentException e) {
            return Optional.empty();
        }
    }
}
