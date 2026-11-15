package com.dailylife.responsibilities.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.OffsetDateTime;

/**
 * Create (name and dueAt required) or PATCH (only fields sent change) a responsibility.
 * reminderDaysBefore is used on create only; afterwards reminders are managed on the task.
 */
public record ResponsibilityRequest(
        @Size(min = 1, max = 200, message = "Name must be 1 to 200 characters.")
        @Pattern(regexp = "(?s).*\\S.*", message = "Name is required.")
        String name,
        @Pattern(regexp = "HOUSING|UTILITIES|TRANSPORT|INSURANCE|HEALTH|SUBSCRIPTION|OTHER",
                message = "Unknown category.")
        String category,
        @DecimalMin(value = "0", message = "Amount cannot be negative.")
        @Digits(integer = 10, fraction = 2, message = "Use at most 2 decimal places.")
        BigDecimal amount,
        Boolean clearAmount,
        @Size(max = 1000, message = "Notes must be at most 1000 characters.") String notes,
        OffsetDateTime dueAt,
        @Size(max = 255) String rrule,
        Boolean clearRrule,
        @Min(value = 0, message = "Must be 0 or more.") @Max(value = 7, message = "At most 7 days before.")
        Integer reminderDaysBefore) {
}
