package com.dailylife.tasks.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.OffsetDateTime;
import java.util.UUID;

public record CreateTaskRequest(
        @NotBlank(message = "Title is required.") @Size(max = 200, message = "Title must be at most 200 characters.")
        String title,
        @Size(max = 10000, message = "Description must be at most 10000 characters.")
        String description,
        @Pattern(regexp = "LOW|MEDIUM|HIGH", message = "Priority must be LOW, MEDIUM or HIGH.")
        String priority,
        @Pattern(regexp = "TODO|IN_PROGRESS", message = "New tasks start as TODO or IN_PROGRESS.")
        String status,
        OffsetDateTime dueAt,
        UUID categoryId,
        UUID parentTaskId,
        @Size(max = 255) String rrule,
        @Min(value = 5, message = "At least 5 minutes.") @Max(value = 480, message = "At most 8 hours.")
        Integer estimatedMinutes) {
}
