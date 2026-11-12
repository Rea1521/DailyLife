package com.dailylife.notifications.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * FR-REM-01: a reminder for a task or an event (exactly one), either relative ({@code offsetMinutes} before the
 * due time or start) or absolute ({@code remindAt}). With neither, the user's default offset is used.
 */
public record CreateReminderRequest(
        UUID taskId,
        UUID eventId,
        @Min(value = 0, message = "Must be 0 or more.") @Max(value = 10080, message = "At most 7 days before.")
        Integer offsetMinutes,
        OffsetDateTime remindAt) {
}
