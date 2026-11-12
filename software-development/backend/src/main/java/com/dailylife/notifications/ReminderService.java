package com.dailylife.notifications;

import com.dailylife.calendar.EventService;
import com.dailylife.calendar.EventTimingChangedEvent;
import com.dailylife.calendar.dto.EventResponse;
import com.dailylife.common.error.ApiException;
import com.dailylife.notifications.dto.CreateReminderRequest;
import com.dailylife.notifications.dto.ReminderResponse;
import com.dailylife.tasks.TaskClosedEvent;
import com.dailylife.tasks.TaskDueChangedEvent;
import com.dailylife.tasks.TaskRolledEvent;
import com.dailylife.tasks.TaskService;
import com.dailylife.tasks.dto.TaskResponse;
import com.dailylife.user.AccountDeletionRequestedEvent;
import com.dailylife.user.UserService;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.event.EventListener;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Public API of reminders (FR-REM-01, FR-REM-05, BR-10, BR-13) and their lifecycle as tasks and events change. */
@Service
public class ReminderService {

    private final ReminderRepository reminders;
    private final TaskService tasks;
    private final EventService events;
    private final UserService users;
    private final ApplicationEventPublisher publisher;
    private final Clock clock;

    public ReminderService(ReminderRepository reminders, TaskService tasks, EventService events, UserService users,
                           ApplicationEventPublisher publisher, Clock clock) {
        this.reminders = reminders;
        this.tasks = tasks;
        this.events = events;
        this.users = users;
        this.publisher = publisher;
        this.clock = clock;
    }

    // ---------------------------------------------------------------- API

    @Transactional
    public ReminderResponse create(UUID userId, CreateReminderRequest req) {
        if ((req.taskId() == null) == (req.eventId() == null)) {
            throw ApiException.validation("taskId", "Give either a taskId or an eventId.");
        }
        if (req.offsetMinutes() != null && req.remindAt() != null) {
            throw ApiException.validation("remindAt", "Use offsetMinutes or remindAt, not both.");
        }
        Instant now = clock.instant();
        Integer offset = req.offsetMinutes();
        if (offset == null && req.remindAt() == null) {
            offset = users.getSettings(userId).defaultReminderMinutes();
        }
        Instant at;
        Instant occurrence = null;
        String title;
        if (req.taskId() != null) {
            TaskResponse t = tasks.get(userId, req.taskId());
            if (!"TODO".equals(t.status()) && !"IN_PROGRESS".equals(t.status())) {
                throw ApiException.validation("taskId", "Completed or cancelled tasks cannot get reminders.");
            }
            title = t.title();
            if (offset != null) {
                if (t.dueAt() == null) {
                    throw ApiException.validation("offsetMinutes", "This task has no due date. Choose a time instead.");
                }
                at = t.dueAt().minus(Duration.ofMinutes(offset));
            } else {
                at = req.remindAt().toInstant();
            }
        } else {
            EventResponse e = events.get(userId, req.eventId());
            title = e.title();
            if (offset != null) {
                EventResponse occ = nextOccurrenceWithFutureReminder(userId, req.eventId(), offset, now)
                        .orElseThrow(() -> ApiException.validation("offsetMinutes",
                                "This event has no upcoming occurrence to remind you about."));
                occurrence = occ.startAt();
                at = occ.startAt().minus(Duration.ofMinutes(offset));
            } else {
                at = req.remindAt().toInstant();
            }
        }
        if (!at.isAfter(now)) {
            throw ApiException.validation(offset != null ? "offsetMinutes" : "remindAt",
                    "That reminder time has already passed.");
        }
        Reminder r = reminders.save(new Reminder(userId, req.taskId(), req.eventId(), offset, at, occurrence, now));
        changed();
        return toResponse(r, title);
    }

    /** Pending reminders, soonest first; optionally only those of one task or event. */
    @Transactional(readOnly = true)
    public List<ReminderResponse> list(UUID userId, UUID taskId, UUID eventId, String status) {
        ReminderStatus wanted = status == null ? ReminderStatus.PENDING : parseStatus(status);
        return reminders.findByUserIdAndStatus(userId, wanted).stream()
                .filter(r -> taskId == null || taskId.equals(r.getTaskId()))
                .filter(r -> eventId == null || eventId.equals(r.getEventId()))
                .sorted(java.util.Comparator.comparing(Reminder::getRemindAt))
                .map(r -> toResponse(r, titleOf(r)))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ReminderResponse> upcoming(UUID userId, int limit) {
        return reminders.findUpcoming(userId, PageRequest.of(0, limit)).stream()
                .map(r -> toResponse(r, titleOf(r))).toList();
    }

    @Transactional
    public void delete(UUID userId, UUID id) {
        reminders.delete(reminders.findByIdAndUserId(id, userId).orElseThrow(() -> ApiException.notFound("Reminder")));
        changed();
    }

    @Transactional(readOnly = true)
    public List<ReminderResponse> exportAll(UUID userId) {
        return reminders.findAllOfUser(userId).stream().map(r -> toResponse(r, titleOf(r))).toList();
    }

    // ---------------------------------------------------------------- lifecycle (BR-10, BR-13, SADS 8.4)

    /** TC-R14: reminders follow a repeating task to its next occurrence. */
    @EventListener
    @Transactional
    public void onTaskRolled(TaskRolledEvent e) {
        Instant now = clock.instant();
        for (Reminder r : reminders.findByTaskId(e.fromTaskId())) {
            if (r.isRelative() && r.getStatus() != ReminderStatus.CANCELLED) {
                r.rearm(e.toTaskId(), e.newDueAt().minus(Duration.ofMinutes(r.getOffsetMinutes())), null, now);
            }
        }
        changed();
    }

    /** BR-13 / FR-REM-05: a completed, skipped or deleted task's pending reminders are cancelled. */
    @EventListener
    @Transactional
    public void onTaskClosed(TaskClosedEvent e) {
        Instant now = clock.instant();
        reminders.findByTaskId(e.taskId()).stream().filter(Reminder::isPending).forEach(r -> r.cancel(now));
        changed();
    }

    /** BR-10: relative reminders move with the due date; removing the due date cancels them. */
    @EventListener
    @Transactional
    public void onTaskDueChanged(TaskDueChangedEvent e) {
        Instant now = clock.instant();
        for (Reminder r : reminders.findByTaskId(e.taskId())) {
            if (!r.isRelative() || r.getStatus() == ReminderStatus.CANCELLED) continue;
            if (e.newDueAt() == null) {
                r.cancel(now);
            } else {
                r.rearm(null, e.newDueAt().minus(Duration.ofMinutes(r.getOffsetMinutes())), null, now);
            }
        }
        changed();
    }

    /** BR-10: relative event reminders are recalculated for the next occurrence. */
    @EventListener
    @Transactional
    public void onEventTimingChanged(EventTimingChangedEvent e) {
        Instant now = clock.instant();
        for (Reminder r : reminders.findByEventId(e.eventId())) {
            if (!r.isRelative() || r.getStatus() == ReminderStatus.CANCELLED) continue;
            Optional<EventResponse> occ = nextOccurrenceWithFutureReminder(e.userId(), e.eventId(),
                    r.getOffsetMinutes(), now);
            if (occ.isPresent()) {
                Instant start = occ.get().startAt();
                r.rearm(null, start.minus(Duration.ofMinutes(r.getOffsetMinutes())), start, now);
            } else {
                r.cancel(now);
            }
        }
        changed();
    }

    /** SADS 8.4 step 1: no reminders are sent while an account is pending deletion. */
    @EventListener
    @Transactional
    public void onAccountDeletionRequested(AccountDeletionRequestedEvent e) {
        Instant now = clock.instant();
        reminders.findByUserIdAndStatus(e.userId(), ReminderStatus.PENDING).forEach(r -> r.cancel(now));
        changed();
    }

    // ---------------------------------------------------------------- internals

    /** The first occurrence from now whose reminder time (start minus offset) is still in the future. */
    Optional<EventResponse> nextOccurrenceWithFutureReminder(UUID userId, UUID eventId, int offset, Instant now) {
        Instant from = now;
        for (int i = 0; i < 5; i++) {
            Optional<EventResponse> occ = events.nextOccurrence(userId, eventId, from);
            if (occ.isEmpty()) return Optional.empty();
            if (occ.get().startAt().minus(Duration.ofMinutes(offset)).isAfter(now)) return occ;
            from = occ.get().startAt().plusSeconds(1);
        }
        return Optional.empty();
    }

    String titleOf(Reminder r) {
        if (r.getTaskId() != null) {
            return tasks.exists(r.getUserId(), r.getTaskId()) ? tasks.get(r.getUserId(), r.getTaskId()).title() : null;
        }
        return events.get(r.getUserId(), r.getEventId()).title();
    }

    private void changed() {
        publisher.publishEvent(new ReminderScheduleChanged());
    }

    private static ReminderStatus parseStatus(String s) {
        try {
            return ReminderStatus.valueOf(s.toUpperCase(java.util.Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw ApiException.validation("status", "Unknown reminder status.");
        }
    }

    static ReminderResponse toResponse(Reminder r, String title) {
        return new ReminderResponse(r.getId(), r.getTaskId(), r.getEventId(), title, r.getOffsetMinutes(),
                r.getRemindAt(), r.getOccurrenceStart(), r.getStatus().name());
    }
}
