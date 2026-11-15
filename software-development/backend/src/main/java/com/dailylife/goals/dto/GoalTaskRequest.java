package com.dailylife.goals.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.OffsetDateTime;

/** A new task created directly under a goal. */
public record GoalTaskRequest(
        @NotBlank(message = "Title is required.") @Size(max = 200, message = "Title must be at most 200 characters.")
        String title,
        OffsetDateTime dueAt) {
}
