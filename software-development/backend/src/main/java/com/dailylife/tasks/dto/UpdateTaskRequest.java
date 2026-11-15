package com.dailylife.tasks.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * PATCH /tasks/{id}: fields left out are unchanged. To remove a value send the matching clear flag
 * (clearDueAt, clearCategory, clearRrule), because JSON null cannot be told apart from "not sent".
 */
public record UpdateTaskRequest(
        @Size(min = 1, max = 200, message = "Title must be 1 to 200 characters.")
        @Pattern(regexp = "(?s).*\\S.*", message = "Title is required.")
        String title,
        @Size(max = 10000, message = "Description must be at most 10000 characters.") String description,
        @Pattern(regexp = "LOW|MEDIUM|HIGH", message = "Priority must be LOW, MEDIUM or HIGH.") String priority,
        @Pattern(regexp = "TODO|IN_PROGRESS|COMPLETED|CANCELLED", message = "Unknown status.") String status,
        OffsetDateTime dueAt,
        UUID categoryId,
        @Size(max = 255) String rrule,
        Boolean clearDueAt,
        Boolean clearCategory,
        Boolean clearRrule,
        @Min(value = 5, message = "At least 5 minutes.") @Max(value = 480, message = "At most 8 hours.")
        Integer estimatedMinutes) {
}
