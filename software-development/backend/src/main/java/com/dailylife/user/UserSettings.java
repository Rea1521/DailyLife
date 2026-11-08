package com.dailylife.user;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;

/** One row per user; the only home of the user's timezone (BR-21). */
@Entity
@Table(name = "user_settings")
public class UserSettings {

    public enum Theme { LIGHT, DARK, SYSTEM }

    @Id
    @Column(name = "user_id")
    private UUID userId;

    @Column(nullable = false, length = 64)
    private String timezone;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private Theme theme = Theme.SYSTEM;

    @Column(name = "push_enabled", nullable = false)
    private boolean pushEnabled = true;

    @Column(name = "email_enabled", nullable = false)
    private boolean emailEnabled = true;

    @Column(name = "default_reminder_minutes", nullable = false)
    private int defaultReminderMinutes = 30;

    protected UserSettings() {
    }

    UserSettings(UUID userId, String timezone) {
        this.userId = userId;
        this.timezone = timezone;
    }

    public UUID getUserId() { return userId; }
    public String getTimezone() { return timezone; }
    public Theme getTheme() { return theme; }
    public boolean isPushEnabled() { return pushEnabled; }
    public boolean isEmailEnabled() { return emailEnabled; }
    public int getDefaultReminderMinutes() { return defaultReminderMinutes; }

    void setTimezone(String timezone) { this.timezone = timezone; }
    void setTheme(Theme theme) { this.theme = theme; }
    void setPushEnabled(boolean v) { this.pushEnabled = v; }
    void setEmailEnabled(boolean v) { this.emailEnabled = v; }
    void setDefaultReminderMinutes(int v) { this.defaultReminderMinutes = v; }
}
