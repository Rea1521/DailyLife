package com.dailylife.inbox.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import java.time.OffsetDateTime;

/** What an inbox item becomes. dueAt is optional for a task; startAt and endAt are required for an event. */
public record ConvertRequest(
        @NotNull(message = "Choose TASK, EVENT or NOTE.")
        @Pattern(regexp = "TASK|EVENT|NOTE", message = "Choose TASK, EVENT or NOTE.")
        String type,
        OffsetDateTime dueAt,
        OffsetDateTime startAt,
        OffsetDateTime endAt) {
}
