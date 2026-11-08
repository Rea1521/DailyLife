package com.dailylife.user.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;

/** PATCH /users/me/settings: only the fields sent are changed. */
public record UpdateSettingsRequest(
        String timezone,
        @Pattern(regexp = "LIGHT|DARK|SYSTEM", message = "Theme must be LIGHT, DARK or SYSTEM.") String theme,
        Boolean pushEnabled,
        Boolean emailEnabled,
        @Min(value = 0, message = "Must be 0 or more.")
        @Max(value = 10080, message = "Must be at most 10080 minutes (7 days).")
        Integer defaultReminderMinutes) {
}
