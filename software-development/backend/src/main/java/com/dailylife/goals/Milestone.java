package com.dailylife.goals;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "goal_milestone")
class Milestone {

    @Id
    private UUID id;

    @Column(name = "goal_id", nullable = false)
    private UUID goalId;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(nullable = false)
    private boolean done;

    @Column(name = "done_at")
    private Instant doneAt;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected Milestone() {
    }

    Milestone(UUID goalId, String title, Instant now) {
        this.id = UUID.randomUUID();
        this.goalId = goalId;
        this.title = title;
        this.createdAt = now;
    }

    UUID getId() { return id; }
    UUID getGoalId() { return goalId; }
    String getTitle() { return title; }
    boolean isDone() { return done; }
    Instant getDoneAt() { return doneAt; }

    void setTitle(String title) { this.title = title; }

    void setDone(boolean done, Instant now) {
        this.done = done;
        this.doneAt = done ? now : null;
    }
}
