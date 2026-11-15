package com.dailylife.goals;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "goal")
class Goal {

    static final String ACTIVE = "ACTIVE";
    static final String ACHIEVED = "ACHIEVED";
    static final String ARCHIVED = "ARCHIVED";

    @Id
    private UUID id;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(columnDefinition = "text")
    private String description;

    @Column(name = "target_date")
    private LocalDate targetDate;

    @Column(nullable = false, length = 10)
    private String status = ACTIVE;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected Goal() {
    }

    Goal(UUID userId, String title, String description, LocalDate targetDate, Instant now) {
        this.id = UUID.randomUUID();
        this.userId = userId;
        this.title = title;
        this.description = description;
        this.targetDate = targetDate;
        this.createdAt = now;
        this.updatedAt = now;
    }

    UUID getId() { return id; }
    String getTitle() { return title; }
    String getDescription() { return description; }
    LocalDate getTargetDate() { return targetDate; }
    String getStatus() { return status; }
    Instant getCreatedAt() { return createdAt; }
    Instant getUpdatedAt() { return updatedAt; }

    void setTitle(String title, Instant now) { this.title = title; this.updatedAt = now; }
    void setDescription(String description, Instant now) { this.description = description; this.updatedAt = now; }
    void setTargetDate(LocalDate targetDate, Instant now) { this.targetDate = targetDate; this.updatedAt = now; }
    void setStatus(String status, Instant now) { this.status = status; this.updatedAt = now; }
}
