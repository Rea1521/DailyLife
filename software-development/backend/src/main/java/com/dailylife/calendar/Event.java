package com.dailylife.calendar;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

/**
 * A single event, the master of a repeating series (rrule set), or an exception that overrides one
 * occurrence of a series (recurrence_parent_id + recurrence_id set; cancelled = deleted occurrence).
 */
@Entity
@Table(name = "event")
class Event {

    @Id
    private UUID id;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(name = "recurrence_parent_id")
    private UUID recurrenceParentId;

    @Column(name = "recurrence_id")
    private Instant recurrenceId;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(columnDefinition = "text")
    private String description;

    @Column(length = 200)
    private String location;

    @Column(name = "start_at", nullable = false)
    private Instant startAt;

    @Column(name = "end_at", nullable = false)
    private Instant endAt;

    @Column(name = "all_day", nullable = false)
    private boolean allDay;

    @Column(nullable = false, length = 64)
    private String timezone;

    @Column(length = 255)
    private String rrule;

    @Column(nullable = false)
    private boolean cancelled;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected Event() {
    }

    Event(UUID userId, String title, Instant startAt, Instant endAt, boolean allDay, String timezone, Instant now) {
        this.id = UUID.randomUUID();
        this.userId = userId;
        this.title = title;
        this.startAt = startAt;
        this.endAt = endAt;
        this.allDay = allDay;
        this.timezone = timezone;
        this.createdAt = now;
        this.updatedAt = now;
    }

    /** An exception row for one occurrence of this series, starting as a copy of it. */
    Event exceptionFor(Instant occurrenceStart, Instant now) {
        Event e = new Event(userId, title, occurrenceStart, occurrenceStart.plus(duration()), allDay, timezone, now);
        e.description = description;
        e.location = location;
        e.recurrenceParentId = id;
        e.recurrenceId = occurrenceStart;
        return e;
    }

    UUID getId() { return id; }
    UUID getUserId() { return userId; }
    UUID getRecurrenceParentId() { return recurrenceParentId; }
    Instant getRecurrenceId() { return recurrenceId; }
    String getTitle() { return title; }
    String getDescription() { return description; }
    String getLocation() { return location; }
    Instant getStartAt() { return startAt; }
    Instant getEndAt() { return endAt; }
    boolean isAllDay() { return allDay; }
    String getTimezone() { return timezone; }
    String getRrule() { return rrule; }
    boolean isCancelled() { return cancelled; }

    boolean isRecurring() { return rrule != null; }
    Duration duration() { return Duration.between(startAt, endAt); }

    void setTitle(String v, Instant now) { title = v; updatedAt = now; }
    void setDescription(String v, Instant now) { description = v; updatedAt = now; }
    void setLocation(String v, Instant now) { location = v; updatedAt = now; }
    void setTimes(Instant start, Instant end, boolean allDay, Instant now) {
        this.startAt = start;
        this.endAt = end;
        this.allDay = allDay;
        updatedAt = now;
    }
    void setRrule(String v, Instant now) { rrule = v; updatedAt = now; }
    void cancel(Instant now) { cancelled = true; updatedAt = now; }
}
