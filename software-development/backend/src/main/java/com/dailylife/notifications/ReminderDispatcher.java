package com.dailylife.notifications;

import com.dailylife.calendar.EventService;
import com.dailylife.calendar.dto.EventResponse;
import com.dailylife.common.mail.MailService;
import com.dailylife.config.AppProperties;
import com.dailylife.config.ReminderProperties;
import com.dailylife.tasks.TaskService;
import com.dailylife.tasks.dto.TaskResponse;
import com.dailylife.user.UserService;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Delivers due reminders (SADS 8.2, BR-11, BR-12). One batch per transaction; rows are claimed with
 * FOR UPDATE SKIP LOCKED so two instances never send the same reminder.
 */
@Component
public class ReminderDispatcher {

    public static final int BATCH = 50;
    private static final Logger log = LoggerFactory.getLogger(ReminderDispatcher.class);
    private static final DateTimeFormatter WHEN = DateTimeFormatter.ofPattern("EEE d MMM, HH:mm", Locale.ENGLISH);
    private static final Duration[] BACKOFF = {
            Duration.ofSeconds(30), Duration.ofMinutes(1), Duration.ofMinutes(2), Duration.ofMinutes(4),
            Duration.ofMinutes(8)};

    private final ReminderRepository reminders;
    private final NotificationRepository notifications;
    private final TaskService tasks;
    private final EventService events;
    private final UserService users;
    private final MailService mail;
    private final ReminderProperties props;
    private final AppProperties app;
    private final Clock clock;

    public ReminderDispatcher(ReminderRepository reminders, NotificationRepository notifications, TaskService tasks,
                              EventService events, UserService users, MailService mail, ReminderProperties props,
                              AppProperties app, Clock clock) {
        this.reminders = reminders;
        this.notifications = notifications;
        this.tasks = tasks;
        this.events = events;
        this.users = users;
        this.mail = mail;
        this.props = props;
        this.app = app;
        this.clock = clock;
    }

    /** Claims and delivers up to {@link #BATCH} due reminders; returns how many were processed. */
    @Transactional
    public int dispatchBatch() {
        Instant now = clock.instant();
        List<Reminder> due = reminders.claimDue(now, BATCH);
        for (Reminder r : due) {
            deliver(r, now);
        }
        return due.size();
    }

    @Transactional(readOnly = true)
    public Optional<Instant> nextDueAt() {
        return reminders.nextDueAt();
    }

    private void deliver(Reminder r, Instant now) {
        r.picked(now);
        Target target = resolve(r);
        if (target == null || !users.isActive(r.getUserId())) {
            r.cancel(now);
            return;
        }
        ZoneId zone = users.zoneOf(r.getUserId());

        // Not deliverable within the window (e.g. the API was asleep): mark MISSED, show it in-app only.
        if (now.isAfter(r.getRemindAt().plus(props.missedAfter()))) {
            inApp(r, "Missed: " + target.title,
                    "This reminder was due " + WHEN.format(r.getRemindAt().atZone(zone)) + " but couldn't be "
                            + "delivered in time. " + target.detail(zone), target, now);
            r.missed(now);
            return;
        }

        inApp(r, target.title, target.detail(zone), target, now);

        boolean emailOk = true;
        if (users.getSettings(r.getUserId()).emailEnabled()
                && !notifications.alreadyDelivered(r.getId(), Notification.Channel.EMAIL, r.getRemindAt())) {
            try {
                mail.send(users.emailOf(r.getUserId()), "Reminder: " + target.title,
                        target.title + "\n" + target.detail(zone) + "\n\nOpen DailyLife: " + app.webBaseUrl()
                                + "\n\nYou can turn email reminders off in Settings.");
                notifications.save(new Notification(r.getUserId(), r.getId(), Notification.Channel.EMAIL,
                        target.title, null, target.linkType, target.linkId, r.getRemindAt(), now));
            } catch (RuntimeException e) {
                emailOk = false;
                int attempt = r.getAttempts();
                boolean giveUp = attempt + 1 >= props.maxAttempts();
                Instant retryAt = now.plus(BACKOFF[Math.min(attempt, BACKOFF.length - 1)]);
                r.failedAttempt(e.getClass().getSimpleName(), retryAt, giveUp, now);
                log.warn("Reminder email failed (attempt {}{})", attempt + 1, giveUp ? ", giving up" : "");
            }
        }
        if (emailOk) {
            r.sent(now);
            rearmIfRepeatingEvent(r, now);
        }
    }

    /** A relative reminder on a repeating event re-arms itself for the next occurrence. */
    private void rearmIfRepeatingEvent(Reminder r, Instant now) {
        if (r.getEventId() == null || !r.isRelative() || r.getOccurrenceStart() == null) return;
        Optional<EventResponse> next = events.nextOccurrence(r.getUserId(), r.getEventId(),
                r.getOccurrenceStart().plusSeconds(1));
        next.filter(EventResponse::recurring).ifPresent(occ -> r.rearm(null,
                occ.startAt().minus(Duration.ofMinutes(r.getOffsetMinutes())), occ.startAt(), now));
    }

    private void inApp(Reminder r, String title, String body, Target target, Instant now) {
        if (!notifications.alreadyDelivered(r.getId(), Notification.Channel.IN_APP, r.getRemindAt())) {
            notifications.save(new Notification(r.getUserId(), r.getId(), Notification.Channel.IN_APP,
                    truncate(title, 200), truncate(body, 500), target.linkType, target.linkId, r.getRemindAt(), now));
        }
    }

    private Target resolve(Reminder r) {
        if (r.getTaskId() != null) {
            if (!tasks.exists(r.getUserId(), r.getTaskId())) return null;
            TaskResponse t = tasks.get(r.getUserId(), r.getTaskId());
            if (!"TODO".equals(t.status()) && !"IN_PROGRESS".equals(t.status())) return null;
            return new Target(t.title(), "TASK", t.id(), t.dueAt(), "Due ");
        }
        EventResponse e = events.get(r.getUserId(), r.getEventId());
        Instant start = r.getOccurrenceStart() != null ? r.getOccurrenceStart() : e.startAt();
        return new Target(e.title(), "EVENT", e.id(), start, "Starts ");
    }

    private static String truncate(String s, int max) {
        return s == null || s.length() <= max ? s : s.substring(0, max - 1) + "…";
    }

    private record Target(String title, String linkType, java.util.UUID linkId, Instant when, String verb) {
        String detail(ZoneId zone) {
            return when == null ? "" : verb + WHEN.format(when.atZone(zone)) + ".";
        }
    }
}
