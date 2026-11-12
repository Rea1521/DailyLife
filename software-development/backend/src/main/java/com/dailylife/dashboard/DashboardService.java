package com.dailylife.dashboard;

import com.dailylife.calendar.EventService;
import com.dailylife.calendar.dto.EventResponse;
import com.dailylife.notes.NoteService;
import com.dailylife.notes.dto.NoteResponse;
import com.dailylife.notifications.ReminderService;
import com.dailylife.notifications.dto.ReminderResponse;
import com.dailylife.tasks.TaskDay;
import com.dailylife.tasks.TaskService;
import com.dailylife.user.UserService;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/** Facade over the other modules; owns no tables (SADS 11.1). Each section fails independently (SADS 8.5). */
@Service
public class DashboardService {

    private static final Logger log = LoggerFactory.getLogger(DashboardService.class);
    private static final int MAX_EVENTS = 10;
    private static final int MAX_PINNED = 5;
    private static final int MAX_REMINDERS = 5;

    private final UserService users;
    private final TaskService tasks;
    private final EventService events;
    private final NoteService notes;
    private final ReminderService reminders;
    private final Clock clock;

    public DashboardService(UserService users, TaskService tasks, EventService events, NoteService notes,
                            ReminderService reminders, Clock clock) {
        this.users = users;
        this.tasks = tasks;
        this.events = events;
        this.notes = notes;
        this.reminders = reminders;
        this.clock = clock;
    }

    public DashboardResponse today(UUID userId) {
        ZoneId zone = users.zoneOf(userId);
        Instant now = clock.instant();
        LocalDate date = LocalDate.ofInstant(now, zone);
        Instant dayStart = date.atStartOfDay(zone).toInstant();
        Instant dayEnd = date.plusDays(1).atStartOfDay(zone).toInstant();
        Instant tomorrowEnd = date.plusDays(2).atStartOfDay(zone).toInstant();
        List<String> unavailable = new ArrayList<>();

        TaskDay day = section("tasks", unavailable, () -> tasks.day(userId, dayStart, dayEnd));
        List<EventResponse> upcoming = section("events", unavailable,
                () -> events.between(userId, now, tomorrowEnd).stream().limit(MAX_EVENTS).toList());
        List<NoteResponse> pinned = section("notes", unavailable, () -> notes.pinned(userId, MAX_PINNED));
        List<ReminderResponse> nextReminders = section("reminders", unavailable,
                () -> reminders.upcoming(userId, MAX_REMINDERS));

        DashboardResponse.TaskCounts counts = day == null ? null : new DashboardResponse.TaskCounts(
                day.dueTodayCount(), day.completedTodayCount(),
                day.dueTodayCount() - day.completedTodayCount(), day.overdueCount());

        return new DashboardResponse(date, zone.getId(), counts,
                day == null ? null : day.dueToday(),
                day == null ? null : day.overdue(),
                upcoming, nextReminders, pinned,
                !unavailable.isEmpty(), unavailable);
    }

    private static <T> T section(String name, List<String> unavailable, Supplier<T> loader) {
        try {
            return loader.get();
        } catch (RuntimeException e) {
            log.warn("Dashboard section '{}' failed: {}", name, e.getClass().getSimpleName());
            unavailable.add(name);
            return null;
        }
    }
}
