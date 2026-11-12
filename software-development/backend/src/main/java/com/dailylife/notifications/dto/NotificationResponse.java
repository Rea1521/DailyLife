package com.dailylife.notifications.dto;

import java.time.Instant;
import java.util.UUID;

/** An in-app notification (FR-REM-04). {@code linkType} is TASK or EVENT; {@code linkId} opens the item. */
public record NotificationResponse(
        UUID id,
        String title,
        String body,
        String linkType,
        UUID linkId,
        boolean read,
        Instant createdAt) {
}
