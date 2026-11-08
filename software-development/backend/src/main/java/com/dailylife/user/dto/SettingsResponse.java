package com.dailylife.user.dto;

public record SettingsResponse(
        String timezone,
        String theme,
        boolean pushEnabled,
        boolean emailEnabled,
        int defaultReminderMinutes) {
}
