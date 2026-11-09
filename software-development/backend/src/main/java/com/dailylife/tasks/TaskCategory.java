package com.dailylife.tasks;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "task_category")
class TaskCategory {

    @Id
    private UUID id;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(nullable = false, length = 50)
    private String name;

    @Column(length = 7)
    private String color;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected TaskCategory() {
    }

    TaskCategory(UUID userId, String name, String color, Instant now) {
        this.id = UUID.randomUUID();
        this.userId = userId;
        this.name = name;
        this.color = color;
        this.createdAt = now;
    }

    UUID getId() { return id; }
    UUID getUserId() { return userId; }
    String getName() { return name; }
    String getColor() { return color; }

    void rename(String name) { this.name = name; }
    void recolour(String color) { this.color = color; }
}
