package com.dailylife.responsibilities;

import com.dailylife.common.error.ApiException;
import com.dailylife.notifications.ReminderService;
import com.dailylife.notifications.dto.CreateReminderRequest;
import com.dailylife.responsibilities.dto.ResponsibilityRequest;
import com.dailylife.responsibilities.dto.ResponsibilityResponse;
import com.dailylife.responsibilities.dto.ResponsibilityResponse.HistoryEntry;
import com.dailylife.tasks.TaskClosedEvent;
import com.dailylife.tasks.TaskRolledEvent;
import com.dailylife.tasks.TaskService;
import com.dailylife.tasks.dto.CreateTaskRequest;
import com.dailylife.tasks.dto.TaskResponse;
import com.dailylife.tasks.dto.UpdateTaskRequest;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Public API of the Life Responsibilities Tracker (FR-RESP): rent, electricity, renewals and the like.
 * Each responsibility is backed by a task, so its due date, repeat rule and reminders are the task's, and
 * it shows up in the task list and on the dashboard. This module adds the category, amount and history.
 */
@Service
public class ResponsibilityService {

    private final ResponsibilityRepository responsibilities;
    private final ResponsibilityHistoryRepository history;
    private final TaskService tasks;
    private final ReminderService reminders;
    private final Clock clock;

    public ResponsibilityService(ResponsibilityRepository responsibilities, ResponsibilityHistoryRepository history,
                                 TaskService tasks, ReminderService reminders, Clock clock) {
        this.responsibilities = responsibilities;
        this.history = history;
        this.tasks = tasks;
        this.reminders = reminders;
        this.clock = clock;
    }

    /** Soonest due first; the ones with nothing scheduled last. */
    @Transactional(readOnly = true)
    public List<ResponsibilityResponse> list(UUID userId) {
        return responsibilities.findByUserIdOrderByCreatedAtAsc(userId).stream().map(this::toResponse)
                .sorted(Comparator.comparing(ResponsibilityResponse::nextDueAt,
                        Comparator.nullsLast(Comparator.naturalOrder())))
                .toList();
    }

    /** Responsibilities due before {@code until}, including overdue ones (weekly review). */
    @Transactional(readOnly = true)
    public List<ResponsibilityResponse> dueBefore(UUID userId, Instant until) {
        return list(userId).stream().filter(r -> r.nextDueAt() != null && r.nextDueAt().isBefore(until)).toList();
    }

    @Transactional(readOnly = true)
    public ResponsibilityResponse get(UUID userId, UUID id) {
        return toResponse(load(userId, id));
    }

    @Transactional
    public ResponsibilityResponse create(UUID userId, ResponsibilityRequest req) {
        if (req.name() == null) {
            throw ApiException.validation("name", "Name is required.");
        }
        if (req.dueAt() == null) {
            throw ApiException.validation("dueAt", "Say when it is next due.");
        }
        Instant now = clock.instant();
        Responsibility r = new Responsibility(userId, req.name().trim(), req.category(), req.amount(), req.notes(),
                now);
        TaskResponse task = schedule(userId, r.getName(), req, now);
        r.setTaskId(task.id(), now);
        responsibilities.save(r);
        return toResponse(r);
    }

    @Transactional
    public ResponsibilityResponse update(UUID userId, UUID id, ResponsibilityRequest req) {
        Instant now = clock.instant();
        Responsibility r = load(userId, id);
        if (req.name() != null) r.setName(req.name().trim(), now);
        if (req.category() != null) r.setCategory(req.category(), now);
        if (Boolean.TRUE.equals(req.clearAmount())) {
            r.setAmount(null, now);
        } else if (req.amount() != null) {
            r.setAmount(req.amount(), now);
        }
        if (req.notes() != null) r.setNotes(req.notes(), now);

        TaskResponse task = openTask(userId, r);
        boolean clearRrule = Boolean.TRUE.equals(req.clearRrule());
        if (task != null) {
            if (req.name() != null || req.dueAt() != null || req.rrule() != null || clearRrule) {
                tasks.update(userId, task.id(), new UpdateTaskRequest(req.name() == null ? null : r.getName(), null,
                        null, null, req.dueAt(), null, req.rrule(), null, null, clearRrule ? Boolean.TRUE : null,
                        null));
            }
        } else if (req.dueAt() != null) {
            // Nothing scheduled any more (a one-off that was done): a new due date schedules it again.
            r.setTaskId(schedule(userId, r.getName(), req, now).id(), now);
        }
        return toResponse(r);
    }

    /** Marks the current occurrence done; a repeating one moves on to its next due date. */
    @Transactional
    public ResponsibilityResponse markDone(UUID userId, UUID id) {
        Responsibility r = load(userId, id);
        TaskResponse task = openTask(userId, r);
        if (task == null) {
            throw ApiException.conflict("NOTHING_DUE", "Nothing is scheduled. Set the next due date first.");
        }
        tasks.complete(userId, task.id(), true);   // history and the move to the next task follow from the events
        return toResponse(r);
    }

    /** Removes the responsibility and its open task (all future repeats); completed history tasks stay. */
    @Transactional
    public void delete(UUID userId, UUID id) {
        Responsibility r = load(userId, id);
        TaskResponse task = openTask(userId, r);
        UUID taskId = task == null ? null : task.id();
        boolean repeating = task != null && task.rrule() != null;
        r.setTaskId(null, clock.instant());
        responsibilities.saveAndFlush(r);
        if (taskId != null) {
            tasks.delete(userId, taskId, repeating ? TaskService.DeleteScope.SERIES : TaskService.DeleteScope.OCCURRENCE);
        }
        responsibilities.delete(r);
    }

    // ---------------------------------------------------------------- follow the task

    /** A repeating task was completed or skipped (here or in the task list): record it and follow the next one. */
    @EventListener
    @Transactional
    public void onTaskRolled(TaskRolledEvent e) {
        responsibilities.findByTaskId(e.fromTaskId()).ifPresent(r -> {
            Instant now = clock.instant();
            TaskResponse old = tasks.get(e.userId(), e.fromTaskId());
            history.save(new ResponsibilityHistory(r.getId(), old.dueAt(), now, !"COMPLETED".equals(old.status())));
            r.setTaskId(e.toTaskId(), now);
        });
    }

    /** A one-off (or the last of a series) was completed. Tasks that are merely deleted are not history. */
    @EventListener
    @Transactional
    public void onTaskClosed(TaskClosedEvent e) {
        responsibilities.findByTaskId(e.taskId()).ifPresent(r -> {
            if (!tasks.exists(e.userId(), e.taskId())) return;
            TaskResponse t = tasks.get(e.userId(), e.taskId());
            if ("COMPLETED".equals(t.status())) {
                history.save(new ResponsibilityHistory(r.getId(), t.dueAt(), clock.instant(), false));
            }
        });
    }

    // ---------------------------------------------------------------- internals

    private TaskResponse schedule(UUID userId, String name, ResponsibilityRequest req, Instant now) {
        TaskResponse task = tasks.create(userId, new CreateTaskRequest(name, null, null, null, req.dueAt(), null,
                null, req.rrule(), null));
        if (req.reminderDaysBefore() != null) {
            Duration before = Duration.ofDays(req.reminderDaysBefore());
            // Only when the reminder time is still ahead; otherwise there is nothing to remind about yet.
            if (req.dueAt().toInstant().minus(before).isAfter(now.plusSeconds(60))) {
                reminders.create(userId, new CreateReminderRequest(task.id(), null, (int) before.toMinutes(), null));
            }
        }
        return task;
    }

    /** The backing task if it still exists and is open. */
    private TaskResponse openTask(UUID userId, Responsibility r) {
        if (r.getTaskId() == null || !tasks.exists(userId, r.getTaskId())) return null;
        TaskResponse t = tasks.get(userId, r.getTaskId());
        return "TODO".equals(t.status()) || "IN_PROGRESS".equals(t.status()) ? t : null;
    }

    private Responsibility load(UUID userId, UUID id) {
        return responsibilities.findByIdAndUserId(id, userId).orElseThrow(() -> ApiException.notFound("Responsibility"));
    }

    private ResponsibilityResponse toResponse(Responsibility r) {
        TaskResponse task = openTask(r.getUserId(), r);
        List<HistoryEntry> entries = history.findTop12ByResponsibilityIdOrderByClosedAtDesc(r.getId()).stream()
                .map(h -> new HistoryEntry(h.getDueAt(), h.getClosedAt(), h.isSkipped())).toList();
        Instant lastDone = entries.stream().filter(h -> !h.skipped()).map(HistoryEntry::closedAt).findFirst()
                .orElse(null);
        return new ResponsibilityResponse(r.getId(), r.getName(), r.getCategory(), r.getAmount(), r.getNotes(),
                task == null ? null : task.id(), task == null ? null : task.dueAt(), task != null && task.overdue(),
                task == null ? null : task.rrule(), lastDone, entries);
    }
}
