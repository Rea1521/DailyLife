package com.dailylife.config;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

/** {@code app.account.*}: how long a deleted account can still be restored (SADS 8.4). */
@ConfigurationProperties(prefix = "app.account")
public record AccountProperties(Duration deletionGrace) {
}
