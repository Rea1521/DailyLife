package com.dailylife.review;

import com.dailylife.calendar.EventService;
import com.dailylife.calendar.dto.EventResponse;
import com.dailylife.goals.GoalService;
import com.dailylife.habits.HabitService;
import com.dailylife.habits.Streaks;
import com.dailylife.inbox.InboxService;
import com.dailylife.responsibilities.ResponsibilityService;
import com.dailylife.review.dto.WeeklyReviewResponse;
import com.dailylife.tasks.TaskService;
import com.dailylife.tasks.dto.TaskResponse;
import com.dailylife.user.UserService;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Weekly life review (FR-REVIEW): what got done, what slipped, and what is coming, across every module. */
@Service
public class ReviewService {

    private static final int LIST_LIMIT = 50;

    private final TaskService tasks;
    private final EventService events;
    private final HabitService habits;
    private final GoalService goals;
    private final ResponsibilityService responsibilities;
    private final InboxService inbox;
    private final UserService users;
    private final Clock clock;

    public ReviewService(TaskService tasks, EventService events, HabitService habits, GoalService goals,
                         ResponsibilityService responsibilities, InboxService inbox, UserService users,
                         Clock clock) {
        this.tasks = tasks;
        this.events = events;
        this.habits = habits;
        this.goals = goals;
        this.responsibilities = responsibilities;
        this.inbox = inbox;
        this.users = users;
        this.clock = clock;
    }

    /** {@code anyDayOfWeek} picks the week; null means the current week. */
    @Transactional(readOnly = true)
    public WeeklyReviewResponse weekly(UUID userId, LocalDate anyDayOfWeek) {
        ZoneId zone = users.zoneOf(userId);
        Instant now = clock.instant();
        LocalDate today = LocalDate.ofInstant(now, zone);
        LocalDate weekStart = Streaks.weekStart(anyDayOfWeek != null ? anyDayOfWeek : today);
        Instant from = weekStart.atStartOfDay(zone).toInstant();
        Instant to = weekStart.plusWeeks(1).atStartOfDay(zone).toInstant();
        Instant nextTo = weekStart.plusWeeks(2).atStartOfDay(zone).toInstant();
        Instant previousFrom = weekStart.minusWeeks(1).atStartOfDay(zone).toInstant();

        List<TaskResponse> completed = tasks.completedBetween(userId, from, to);
        List<Integer> byDay = new ArrayList<>(Collections.nCopies(7, 0));
        for (TaskResponse t : completed) {
            int index = (int) (LocalDate.ofInstant(t.completedAt(), zone).toEpochDay() - weekStart.toEpochDay());
            if (index >= 0 && index < 7) byDay.set(index, byDay.get(index) + 1);
        }
        int previous = tasks.completedBetween(userId, previousFrom, from).size();

        // Slipped: still open and already past due (as of now for this week, as of the week's end for older weeks).
        Instant slippedBefore = now.isBefore(to) ? now : to;
        List<TaskResponse> slipped = tasks.overdue(userId, slippedBefore, LIST_LIMIT);
        List<TaskResponse> upcoming = tasks.dueBetween(userId, to, nextTo).stream()
                .filter(t -> "TODO".equals(t.status()) || "IN_PROGRESS".equals(t.status()))
                .limit(LIST_LIMIT).toList();

        int eventCount = events.between(userId, from, to).size();
        List<EventResponse> nextWeekEvents = events.between(userId, to, nextTo).stream().limit(LIST_LIMIT).toList();

        return new WeeklyReviewResponse(weekStart, weekStart.plusDays(6), weekStart.equals(Streaks.weekStart(today)),
                completed.size(), previous, byDay,
                completed.stream().limit(LIST_LIMIT).toList(), slipped, upcoming, eventCount, nextWeekEvents,
                habits.forWeek(userId, weekStart), goals.list(userId, "ACTIVE"),
                responsibilities.dueBefore(userId, nextTo), inbox.waitingCount(userId));
    }
}
