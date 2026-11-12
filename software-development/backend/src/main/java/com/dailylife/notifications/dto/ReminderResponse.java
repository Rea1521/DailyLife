package com.dailylife.notifications.dto;

import java.time.Instant;
import java.util.UUID;

public record ReminderResponse(
        UUID id,
        UUID taskId,
        UUID eventId,
        String title,
        Integer offsetMinutes,
        Instant remindAt,
        Instant occurrenceStart,
        String status) {
}
