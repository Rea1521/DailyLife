package com.dailylife.notifications;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/** A reminder for one task or one event (BR-10). Relative reminders keep offsetMinutes and follow their target. */
@Entity
@Table(name = "reminder")
class Reminder {

    @Id
    private UUID id;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(name = "task_id")
    private UUID taskId;

    @Column(name = "event_id")
    private UUID eventId;

    @Column(name = "offset_minutes")
    private Integer offsetMinutes;

    @Column(name = "remind_at", nullable = false)
    private Instant remindAt;

    /** For event reminders: the occurrence this reminder is for. */
    @Column(name = "occurrence_start")
    private Instant occurrenceStart;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private ReminderStatus status = ReminderStatus.PENDING;

    @Column(nullable = false)
    private int attempts;

    @Column(name = "next_attempt_at")
    private Instant nextAttemptAt;

    @Column(name = "picked_at")
    private Instant pickedAt;

    @Column(name = "accepted_at")
    private Instant acceptedAt;

    @Column(name = "last_error", length = 200)
    private String lastError;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected Reminder() {
    }

    Reminder(UUID userId, UUID taskId, UUID eventId, Integer offsetMinutes, Instant remindAt, Instant occurrenceStart,
             Instant now) {
        this.id = UUID.randomUUID();
        this.userId = userId;
        this.taskId = taskId;
        this.eventId = eventId;
        this.offsetMinutes = offsetMinutes;
        this.remindAt = remindAt;
        this.occurrenceStart = occurrenceStart;
        this.createdAt = now;
        this.updatedAt = now;
    }

    UUID getId() { return id; }
    UUID getUserId() { return userId; }
    UUID getTaskId() { return taskId; }
    UUID getEventId() { return eventId; }
    Integer getOffsetMinutes() { return offsetMinutes; }
    Instant getRemindAt() { return remindAt; }
    Instant getOccurrenceStart() { return occurrenceStart; }
    ReminderStatus getStatus() { return status; }
    int getAttempts() { return attempts; }
    Instant getNextAttemptAt() { return nextAttemptAt; }
    Instant getAcceptedAt() { return acceptedAt; }
    String getLastError() { return lastError; }

    boolean isRelative() { return offsetMinutes != null; }
    boolean isPending() { return status == ReminderStatus.PENDING; }

    /** Points the reminder at a (new) time and re-arms it (snooze, edits, rolled tasks, next event occurrence). */
    void rearm(UUID newTaskId, Instant newRemindAt, Instant newOccurrenceStart, Instant now) {
        if (newTaskId != null) this.taskId = newTaskId;
        this.remindAt = newRemindAt;
        this.occurrenceStart = newOccurrenceStart;
        this.status = ReminderStatus.PENDING;
        this.attempts = 0;
        this.nextAttemptAt = null;
        this.pickedAt = null;
        this.lastError = null;
        this.updatedAt = now;
    }

    void picked(Instant now) { this.pickedAt = now; this.updatedAt = now; }

    void sent(Instant now) {
        this.status = ReminderStatus.SENT;
        this.acceptedAt = now;
        this.nextAttemptAt = null;
        this.updatedAt = now;
    }

    /** A channel failed; retry later, or give up after the last attempt. */
    void failedAttempt(String error, Instant retryAt, boolean giveUp, Instant now) {
        this.attempts++;
        this.lastError = error == null ? null : error.substring(0, Math.min(200, error.length()));
        this.status = giveUp ? ReminderStatus.FAILED : ReminderStatus.PENDING;
        this.nextAttemptAt = giveUp ? null : retryAt;
        this.updatedAt = now;
    }

    void missed(Instant now) { this.status = ReminderStatus.MISSED; this.nextAttemptAt = null; this.updatedAt = now; }

    void cancel(Instant now) { this.status = ReminderStatus.CANCELLED; this.nextAttemptAt = null; this.updatedAt = now; }
}
