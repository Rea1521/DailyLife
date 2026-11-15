package com.dailylife.tasks;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import org.hibernate.annotations.Formula;

@Entity
@Table(name = "task")
class Task {

    @Id
    private UUID id;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(name = "category_id")
    private UUID categoryId;

    @Column(name = "parent_task_id")
    private UUID parentTaskId;

    @Column(name = "series_id")
    private UUID seriesId;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(columnDefinition = "text")
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private TaskPriority priority = TaskPriority.MEDIUM;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 15)
    private TaskStatus status = TaskStatus.TODO;

    @Column(name = "due_at")
    private Instant dueAt;

    @Column(length = 255)
    private String rrule;

    @Column(length = 64)
    private String timezone;

    @Column(name = "series_start")
    private Instant seriesStart;

    @Column(name = "occurrence_index", nullable = false)
    private int occurrenceIndex = 1;

    @Column(nullable = false)
    private boolean skipped;

    @Column(name = "completed_at")
    private Instant completedAt;

    @Column(name = "goal_id")
    private UUID goalId;

    @Column(name = "estimated_minutes")
    private Integer estimatedMinutes;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    /** Lets the API sort HIGH > MEDIUM > LOW (FR-TASK-12). */
    @Formula("case priority when 'HIGH' then 3 when 'MEDIUM' then 2 else 1 end")
    private int priorityRank;

    protected Task() {
    }

    Task(UUID userId, String title, Instant now) {
        this.id = UUID.randomUUID();
        this.userId = userId;
        this.title = title;
        this.createdAt = now;
        this.updatedAt = now;
    }

    /** Copy for the next occurrence of a series: same content, new due date, open again. */
    Task nextOccurrence(Instant nextDue, Instant now) {
        Task t = new Task(userId, title, now);
        t.description = description;
        t.priority = priority;
        t.categoryId = categoryId;
        t.seriesId = seriesId;
        t.rrule = rrule;
        t.timezone = timezone;
        t.seriesStart = seriesStart;
        t.occurrenceIndex = occurrenceIndex + 1;
        t.goalId = goalId;
        t.estimatedMinutes = estimatedMinutes;
        t.dueAt = nextDue;
        return t;
    }

    /** Copy of a subtask for the parent's next occurrence. */
    Task copyAsSubtaskOf(UUID newParentId, Instant now) {
        Task t = new Task(userId, title, now);
        t.description = description;
        t.priority = priority;
        t.parentTaskId = newParentId;
        return t;
    }

    UUID getId() { return id; }
    UUID getUserId() { return userId; }
    UUID getCategoryId() { return categoryId; }
    UUID getParentTaskId() { return parentTaskId; }
    UUID getSeriesId() { return seriesId; }
    String getTitle() { return title; }
    String getDescription() { return description; }
    TaskPriority getPriority() { return priority; }
    TaskStatus getStatus() { return status; }
    Instant getDueAt() { return dueAt; }
    String getRrule() { return rrule; }
    String getTimezone() { return timezone; }
    Instant getSeriesStart() { return seriesStart; }
    int getOccurrenceIndex() { return occurrenceIndex; }
    boolean isSkipped() { return skipped; }
    Instant getCompletedAt() { return completedAt; }
    UUID getGoalId() { return goalId; }
    Integer getEstimatedMinutes() { return estimatedMinutes; }
    Instant getCreatedAt() { return createdAt; }
    Instant getUpdatedAt() { return updatedAt; }

    boolean isRecurring() { return rrule != null; }
    boolean isSubtask() { return parentTaskId != null; }

    boolean isOverdue(Instant now) {
        return dueAt != null && status.isOpen() && dueAt.isBefore(now);
    }

    void setTitle(String title, Instant now) { this.title = title; touch(now); }
    void setDescription(String description, Instant now) { this.description = description; touch(now); }
    void setPriority(TaskPriority priority, Instant now) { this.priority = priority; touch(now); }
    void setCategoryId(UUID categoryId, Instant now) { this.categoryId = categoryId; touch(now); }
    void setParentTaskId(UUID parentTaskId) { this.parentTaskId = parentTaskId; }
    void setGoalId(UUID goalId, Instant now) { this.goalId = goalId; touch(now); }
    void setEstimatedMinutes(Integer minutes, Instant now) { this.estimatedMinutes = minutes; touch(now); }
    void setDueAt(Instant dueAt, Instant now) { this.dueAt = dueAt; touch(now); }

    void setStatusOpen(TaskStatus status, Instant now) {
        this.status = status;
        this.completedAt = null;
        touch(now);
    }

    void complete(Instant now) {
        this.status = TaskStatus.COMPLETED;
        this.completedAt = now;
        touch(now);
    }

    void cancel(boolean skipped, Instant now) {
        this.status = TaskStatus.CANCELLED;
        this.completedAt = null;
        this.skipped = skipped;
        touch(now);
    }

    /** Starts (or restarts) a series anchored on the current due date. */
    void startSeries(String rrule, String timezone, Instant now) {
        this.rrule = rrule;
        this.timezone = timezone;
        this.seriesStart = dueAt;
        this.seriesId = seriesId != null ? seriesId : UUID.randomUUID();
        this.occurrenceIndex = 1;
        touch(now);
    }

    void endSeries(Instant now) {
        this.rrule = null;
        this.timezone = null;
        this.seriesStart = null;
        touch(now);
    }

    private void touch(Instant now) {
        this.updatedAt = now;
    }
}
