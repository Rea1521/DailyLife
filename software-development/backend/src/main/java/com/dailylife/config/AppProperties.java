package com.dailylife.config;

import java.time.Duration;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

/** Typed view of the {@code app.*} settings in application.yml. */
@ConfigurationProperties(prefix = "app")
public record AppProperties(
        String webBaseUrl,
        String mailFrom,
        Security security,
        Cors cors,
        RateLimit rateLimit) {

    public record Security(
            String jwtSecret,
            Duration accessTokenTtl,
            Duration refreshTokenTtl,
            Duration passwordResetTtl,
            int bcryptStrength,
            boolean cookieSecure,
            String cookieSameSite) {
    }

    public record Cors(List<String> allowedOrigins) {
    }

    public record RateLimit(int perIpPerMinute, int perEmailPerMinute) {
    }
}
