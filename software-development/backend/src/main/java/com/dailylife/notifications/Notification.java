package com.dailylife.notifications;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/** One delivery on one channel. IN_APP rows are the user's notification inbox (FR-REM-04). */
@Entity
@Table(name = "notification")
class Notification {

    enum Channel { IN_APP, EMAIL, PUSH }

    @Id
    private UUID id;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(name = "reminder_id")
    private UUID reminderId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private Channel channel;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(length = 500)
    private String body;

    @Column(name = "link_type", length = 10)
    private String linkType;

    @Column(name = "link_id")
    private UUID linkId;

    @Column(name = "scheduled_for")
    private Instant scheduledFor;

    @Column(name = "read_at")
    private Instant readAt;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected Notification() {
    }

    Notification(UUID userId, UUID reminderId, Channel channel, String title, String body, String linkType,
                 UUID linkId, Instant scheduledFor, Instant now) {
        this.id = UUID.randomUUID();
        this.userId = userId;
        this.reminderId = reminderId;
        this.channel = channel;
        this.title = title;
        this.body = body;
        this.linkType = linkType;
        this.linkId = linkId;
        this.scheduledFor = scheduledFor;
        this.createdAt = now;
    }

    UUID getId() { return id; }
    String getTitle() { return title; }
    String getBody() { return body; }
    String getLinkType() { return linkType; }
    UUID getLinkId() { return linkId; }
    Instant getReadAt() { return readAt; }
    Instant getCreatedAt() { return createdAt; }

    void markRead(Instant now) { if (readAt == null) readAt = now; }
}
