package com.dailylife.habits.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Create (name required) or PATCH (only fields sent change) a habit. */
public record HabitRequest(
        @Size(min = 1, max = 100, message = "Name must be 1 to 100 characters.")
        @Pattern(regexp = "(?s).*\\S.*", message = "Name is required.")
        String name,
        @Pattern(regexp = "DAILY|WEEKLY", message = "Frequency must be DAILY or WEEKLY.") String frequency,
        @Min(value = 1, message = "At least once a week.") @Max(value = 7, message = "At most 7 days a week.")
        Integer targetPerWeek,
        Boolean archived) {
}
