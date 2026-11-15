package com.dailylife.goals.dto;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

/** Create (title required) or PATCH (only fields sent change) a goal. */
public record GoalRequest(
        @Size(min = 1, max = 200, message = "Title must be 1 to 200 characters.")
        @Pattern(regexp = "(?s).*\\S.*", message = "Title is required.")
        String title,
        @Size(max = 10000, message = "Description must be at most 10000 characters.") String description,
        LocalDate targetDate,
        Boolean clearTargetDate,
        @Pattern(regexp = "ACTIVE|ACHIEVED|ARCHIVED", message = "Status must be ACTIVE, ACHIEVED or ARCHIVED.")
        String status) {
}
