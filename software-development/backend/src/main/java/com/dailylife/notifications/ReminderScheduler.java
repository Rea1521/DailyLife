package com.dailylife.notifications;

import com.dailylife.config.ReminderProperties;
import java.time.Clock;
import java.time.Instant;
import java.util.Optional;
import java.util.concurrent.ScheduledFuture;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.TaskScheduler;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * DEC-05: one in-memory wake-up for the earliest pending reminder, so the database is only touched when something
 * is due or changes (Neon can scale to zero in between). Re-checked on start-up, after every change, after every
 * run, and once an hour as a safety net.
 */
@Component
public class ReminderScheduler {

    private static final Logger log = LoggerFactory.getLogger(ReminderScheduler.class);

    private final ReminderDispatcher dispatcher;
    private final TaskScheduler taskScheduler;
    private final ReminderProperties props;
    private final Clock clock;

    private ScheduledFuture<?> pending;
    private Instant pendingAt;

    public ReminderScheduler(ReminderDispatcher dispatcher, TaskScheduler taskScheduler, ReminderProperties props,
                             Clock clock) {
        this.dispatcher = dispatcher;
        this.taskScheduler = taskScheduler;
        this.props = props;
        this.clock = clock;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void onStartup() {
        if (!props.schedulerEnabled()) return;
        runDue();
        refresh();
    }

    @Scheduled(fixedDelayString = "${app.reminders.resync-interval:PT60M}",
            initialDelayString = "${app.reminders.resync-interval:PT60M}")
    public void hourlyResync() {
        if (!props.schedulerEnabled()) return;
        runDue();
        refresh();
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void onScheduleChanged(ReminderScheduleChanged event) {
        if (props.schedulerEnabled()) refresh();
    }

    synchronized void refresh() {
        Optional<Instant> next;
        try {
            next = dispatcher.nextDueAt();
        } catch (RuntimeException e) {
            log.warn("Could not read next reminder time: {}", e.getClass().getSimpleName());
            return;
        }
        if (next.isEmpty()) {
            cancelPending();
            return;
        }
        Instant at = next.get().isBefore(clock.instant()) ? clock.instant() : next.get();
        if (pending != null && !pending.isDone() && at.equals(pendingAt)) return;
        cancelPending();
        pendingAt = at;
        pending = taskScheduler.schedule(this::fire, at);
    }

    private void fire() {
        try {
            runDue();
        } catch (RuntimeException e) {
            log.error("Reminder run failed", e);
        } finally {
            refresh();
        }
    }

    private void runDue() {
        for (int i = 0; i < 20; i++) {
            if (dispatcher.dispatchBatch() < ReminderDispatcher.BATCH) return;
        }
    }

    private void cancelPending() {
        if (pending != null) pending.cancel(false);
        pending = null;
        pendingAt = null;
    }
}
