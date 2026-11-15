package com.dailylife.responsibilities;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "responsibility")
class Responsibility {

    @Id
    private UUID id;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    /** The task that carries the due date, repeat rule and reminders; moves on each time it is done. */
    @Column(name = "task_id")
    private UUID taskId;

    @Column(nullable = false, length = 200)
    private String name;

    @Column(nullable = false, length = 20)
    private String category = "OTHER";

    @Column(precision = 12, scale = 2)
    private BigDecimal amount;

    @Column(length = 1000)
    private String notes;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected Responsibility() {
    }

    Responsibility(UUID userId, String name, String category, BigDecimal amount, String notes, Instant now) {
        this.id = UUID.randomUUID();
        this.userId = userId;
        this.name = name;
        this.category = category == null ? "OTHER" : category;
        this.amount = amount;
        this.notes = notes;
        this.createdAt = now;
        this.updatedAt = now;
    }

    UUID getId() { return id; }
    UUID getUserId() { return userId; }
    UUID getTaskId() { return taskId; }
    String getName() { return name; }
    String getCategory() { return category; }
    BigDecimal getAmount() { return amount; }
    String getNotes() { return notes; }
    Instant getCreatedAt() { return createdAt; }

    void setTaskId(UUID taskId, Instant now) { this.taskId = taskId; this.updatedAt = now; }
    void setName(String name, Instant now) { this.name = name; this.updatedAt = now; }
    void setCategory(String category, Instant now) { this.category = category; this.updatedAt = now; }
    void setAmount(BigDecimal amount, Instant now) { this.amount = amount; this.updatedAt = now; }
    void setNotes(String notes, Instant now) { this.notes = notes; this.updatedAt = now; }
}
