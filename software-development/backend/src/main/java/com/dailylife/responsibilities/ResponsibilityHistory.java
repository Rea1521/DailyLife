package com.dailylife.responsibilities;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "responsibility_history")
class ResponsibilityHistory {

    @Id
    private UUID id;

    @Column(name = "responsibility_id", nullable = false)
    private UUID responsibilityId;

    @Column(name = "due_at")
    private Instant dueAt;

    @Column(name = "closed_at", nullable = false)
    private Instant closedAt;

    @Column(nullable = false)
    private boolean skipped;

    protected ResponsibilityHistory() {
    }

    ResponsibilityHistory(UUID responsibilityId, Instant dueAt, Instant closedAt, boolean skipped) {
        this.id = UUID.randomUUID();
        this.responsibilityId = responsibilityId;
        this.dueAt = dueAt;
        this.closedAt = closedAt;
        this.skipped = skipped;
    }

    Instant getDueAt() { return dueAt; }
    Instant getClosedAt() { return closedAt; }
    boolean isSkipped() { return skipped; }
}
