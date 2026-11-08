package com.dailylife.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.dailylife.config.AppProperties;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class JwtServiceTest {

    private static AppProperties props(String secret) {
        return new AppProperties("http://localhost", "x@y.z",
                new AppProperties.Security(secret, Duration.ofMinutes(15), Duration.ofDays(30),
                        Duration.ofMinutes(30), 4, false, "Strict"),
                new AppProperties.Cors(List.of()), new AppProperties.RateLimit(30, 5));
    }

    private static final String SECRET = "unit-test-secret-unit-test-secret-1234";

    @Test
    void issuedTokenVerifiesToSameUser() {
        JwtService jwt = new JwtService(props(SECRET), Clock.systemUTC());
        UUID user = UUID.randomUUID();
        assertThat(jwt.verify(jwt.issue(user))).contains(user);
    }

    @Test
    void expiredTokenIsRejected() {
        Instant issuedAt = Instant.parse("2026-11-08T08:00:00Z");
        JwtService issuer = new JwtService(props(SECRET), Clock.fixed(issuedAt, ZoneOffset.UTC));
        String token = issuer.issue(UUID.randomUUID());
        JwtService later = new JwtService(props(SECRET),
                Clock.fixed(issuedAt.plus(Duration.ofMinutes(16)), ZoneOffset.UTC));
        assertThat(later.verify(token)).isEmpty();
    }

    @Test
    void tokenSignedWithAnotherSecretIsRejected() {
        String token = new JwtService(props(SECRET), Clock.systemUTC()).issue(UUID.randomUUID());
        JwtService other = new JwtService(props("a-completely-different-secret-0987654321"), Clock.systemUTC());
        assertThat(other.verify(token)).isEmpty();
        assertThat(other.verify("garbage")).isEmpty();
    }

    @Test
    void shortSecretIsRefusedAtStartup() {
        assertThatThrownBy(() -> new JwtService(props("too-short"), Clock.systemUTC()))
                .isInstanceOf(IllegalStateException.class);
    }
}
