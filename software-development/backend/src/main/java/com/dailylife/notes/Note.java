package com.dailylife.notes;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "note")
class Note {

    @Id
    private UUID id;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(nullable = false, columnDefinition = "text")
    private String content;

    @Column(nullable = false)
    private boolean pinned;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected Note() {
    }

    Note(UUID userId, String title, String content, boolean pinned, Instant now) {
        this.id = UUID.randomUUID();
        this.userId = userId;
        this.title = title;
        this.content = content;
        this.pinned = pinned;
        this.createdAt = now;
        this.updatedAt = now;
    }

    UUID getId() { return id; }
    String getTitle() { return title; }
    String getContent() { return content; }
    boolean isPinned() { return pinned; }
    Instant getCreatedAt() { return createdAt; }
    Instant getUpdatedAt() { return updatedAt; }

    void edit(String title, String content, Instant now) {
        if (title != null) this.title = title;
        if (content != null) this.content = content;
        this.updatedAt = now;
    }

    void pin(boolean pinned, Instant now) {
        this.pinned = pinned;
        this.updatedAt = now;
    }

    boolean isEmpty() {
        return title.isBlank() && content.isBlank();
    }
}
