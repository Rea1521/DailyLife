package com.dailylife.habits;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "habit")
class Habit {

    static final String DAILY = "DAILY";
    static final String WEEKLY = "WEEKLY";

    @Id
    private UUID id;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(nullable = false, length = 10)
    private String frequency = DAILY;

    @Column(name = "target_per_week", nullable = false)
    private int targetPerWeek = 7;

    @Column(nullable = false)
    private boolean archived;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected Habit() {
    }

    Habit(UUID userId, String name, Instant now) {
        this.id = UUID.randomUUID();
        this.userId = userId;
        this.name = name;
        this.createdAt = now;
    }

    UUID getId() { return id; }
    String getName() { return name; }
    String getFrequency() { return frequency; }
    int getTargetPerWeek() { return targetPerWeek; }
    boolean isArchived() { return archived; }
    Instant getCreatedAt() { return createdAt; }
    boolean isDaily() { return DAILY.equals(frequency); }

    void setName(String name) { this.name = name; }
    void setArchived(boolean archived) { this.archived = archived; }

    /** A daily habit always aims for every day; a weekly habit for 1 to 7 days a week. */
    void setSchedule(String frequency, Integer targetPerWeek) {
        this.frequency = frequency;
        this.targetPerWeek = DAILY.equals(frequency) ? 7 : Math.max(1, Math.min(7, targetPerWeek == null ? 3 : targetPerWeek));
    }
}
