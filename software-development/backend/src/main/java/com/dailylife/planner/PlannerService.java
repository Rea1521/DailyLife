package com.dailylife.planner;

import com.dailylife.calendar.EventService;
import com.dailylife.calendar.dto.EventRequest;
import com.dailylife.calendar.dto.EventResponse;
import com.dailylife.planner.DayPlanner.Candidate;
import com.dailylife.planner.DayPlanner.Interval;
import com.dailylife.planner.dto.AcceptPlanRequest;
import com.dailylife.planner.dto.PlanResponse;
import com.dailylife.tasks.TaskDay;
import com.dailylife.tasks.TaskService;
import com.dailylife.tasks.dto.TaskResponse;
import com.dailylife.user.UserService;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Smart Daily Planner (FR-PLAN): suggests when to do today's and overdue tasks around the day's events.
 * The suggestion is only saved, as calendar events linked to the tasks, when the user accepts it.
 */
@Service
public class PlannerService {

    static final LocalTime DAY_START = LocalTime.of(7, 0);
    static final LocalTime DAY_END = LocalTime.of(21, 0);
    static final int DEFAULT_MINUTES = 30;
    private static final int SLOT_MINUTES = 15;

    private final TaskService tasks;
    private final EventService events;
    private final UserService users;
    private final Clock clock;

    public PlannerService(TaskService tasks, EventService events, UserService users, Clock clock) {
        this.tasks = tasks;
        this.events = events;
        this.users = users;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public PlanResponse suggest(UUID userId, LocalDate date) {
        ZoneId zone = users.zoneOf(userId);
        Instant now = clock.instant();
        LocalDate day = date != null ? date : LocalDate.ofInstant(now, zone);
        Instant dayStart = day.atStartOfDay(zone).toInstant();
        Instant dayEnd = day.plusDays(1).atStartOfDay(zone).toInstant();
        Instant windowEnd = day.atTime(DAY_END).atZone(zone).toInstant();
        Instant windowStart = day.atTime(DAY_START).atZone(zone).toInstant();
        Instant earliest = roundUpToSlot(now);
        if (earliest.isAfter(windowStart)) windowStart = earliest;   // never plan in the past

        List<EventResponse> dayEvents = events.between(userId, dayStart, dayEnd);
        List<Interval> busy = dayEvents.stream().filter(e -> !e.allDay())
                .map(e -> new Interval(e.startAt(), e.endAt())).toList();

        // Candidates: open tasks due on the day, plus overdue ones. Tasks that already have time blocked
        // on the day (a linked event) are left out.
        TaskDay taskDay = tasks.day(userId, dayStart, dayEnd);
        Map<UUID, TaskResponse> open = new LinkedHashMap<>();
        for (TaskResponse t : taskDay.overdue()) open.put(t.id(), t);
        for (TaskResponse t : taskDay.dueToday()) {
            if ("TODO".equals(t.status()) || "IN_PROGRESS".equals(t.status())) open.put(t.id(), t);
        }
        List<Candidate> candidates = new ArrayList<>();
        for (TaskResponse t : open.values()) {
            boolean alreadyBlocked = events.forTask(userId, t.id()).stream()
                    .anyMatch(e -> e.startAt().isBefore(dayEnd) && e.endAt().isAfter(dayStart));
            if (alreadyBlocked) continue;
            candidates.add(new Candidate(t.id(), rank(t.priority()), t.dueAt(), minutesOf(t)));
        }

        DayPlanner.Plan plan = DayPlanner.plan(windowStart, windowEnd, busy, candidates);
        List<PlanResponse.Block> blocks = plan.placements().stream().map(p -> {
            TaskResponse t = open.get(p.taskId());
            return new PlanResponse.Block(t.id(), t.title(), t.priority(), p.start(), p.end(), t.dueAt(),
                    t.overdue(), p.late());
        }).toList();
        List<PlanResponse.Unscheduled> unscheduled = plan.unscheduled().stream().map(id -> {
            TaskResponse t = open.get(id);
            return new PlanResponse.Unscheduled(t.id(), t.title(), minutesOf(t));
        }).toList();
        return new PlanResponse(day, windowStart, windowEnd, blocks, unscheduled);
    }

    /** Saves the accepted blocks as calendar events linked to their tasks. */
    @Transactional
    public List<EventResponse> accept(UUID userId, AcceptPlanRequest req) {
        List<EventResponse> created = new ArrayList<>();
        for (AcceptPlanRequest.Block b : req.blocks()) {
            TaskResponse t = tasks.get(userId, b.taskId());
            EventResponse e = events.create(userId,
                    new EventRequest(t.title(), null, null, b.startAt(), b.endAt(), false, null, null));
            events.link(userId, e.id(), t.id());
            created.add(e);
        }
        return created;
    }

    private static Instant roundUpToSlot(Instant t) {
        Instant floor = t.truncatedTo(ChronoUnit.HOURS);
        long minutes = ChronoUnit.MINUTES.between(floor, t);
        long slots = (minutes + SLOT_MINUTES) / SLOT_MINUTES;   // always the next slot boundary
        return floor.plus(slots * SLOT_MINUTES, ChronoUnit.MINUTES);
    }

    private static int minutesOf(TaskResponse t) {
        return t.estimatedMinutes() != null ? t.estimatedMinutes() : DEFAULT_MINUTES;
    }

    private static int rank(String priority) {
        return "HIGH".equals(priority) ? 3 : "MEDIUM".equals(priority) ? 2 : 1;
    }
}
