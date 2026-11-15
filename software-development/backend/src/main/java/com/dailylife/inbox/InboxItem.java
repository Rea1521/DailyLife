package com.dailylife.inbox;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "inbox_item")
class InboxItem {

    @Id
    private UUID id;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(nullable = false, length = 1000)
    private String text;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "processed_at")
    private Instant processedAt;

    @Column(name = "converted_type", length = 10)
    private String convertedType;

    @Column(name = "converted_id")
    private UUID convertedId;

    protected InboxItem() {
    }

    InboxItem(UUID userId, String text, Instant now) {
        this.id = UUID.randomUUID();
        this.userId = userId;
        this.text = text;
        this.createdAt = now;
    }

    UUID getId() { return id; }
    String getText() { return text; }
    Instant getCreatedAt() { return createdAt; }
    Instant getProcessedAt() { return processedAt; }
    String getConvertedType() { return convertedType; }
    UUID getConvertedId() { return convertedId; }

    void setText(String text) { this.text = text; }

    void converted(String type, UUID id, Instant now) {
        this.convertedType = type;
        this.convertedId = id;
        this.processedAt = now;
    }
}
