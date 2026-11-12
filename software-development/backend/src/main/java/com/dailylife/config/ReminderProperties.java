package com.dailylife.config;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

/** {@code app.reminders.*} (SADS 8.2, DEC-05). */
@ConfigurationProperties(prefix = "app.reminders")
public record ReminderProperties(
        boolean schedulerEnabled,
        Duration missedAfter,
        int maxAttempts,
        Duration resyncInterval) {
}
