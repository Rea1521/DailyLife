package com.dailylife.habits;

import com.dailylife.common.error.ApiException;
import com.dailylife.habits.dto.HabitRequest;
import com.dailylife.habits.dto.HabitResponse;
import com.dailylife.user.UserService;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Public API of the habits module (FR-HAB): daily or weekly habits, check-ins and streaks. */
@Service
public class HabitService {

    private static final int RECENT_DAYS = 35;

    private final HabitRepository habits;
    private final HabitLogRepository logs;
    private final UserService users;
    private final Clock clock;

    public HabitService(HabitRepository habits, HabitLogRepository logs, UserService users, Clock clock) {
        this.habits = habits;
        this.logs = logs;
        this.users = users;
        this.clock = clock;
    }

    /** Active habits; with {@code includeArchived} also the archived ones. Counts are as of the given week. */
    @Transactional(readOnly = true)
    public List<HabitResponse> list(UUID userId, boolean includeArchived) {
        LocalDate today = today(userId);
        List<Habit> found = includeArchived
                ? habits.findByUserIdOrderByCreatedAtAsc(userId)
                : habits.findByUserIdAndArchivedOrderByCreatedAtAsc(userId, false);
        return found.stream().map(h -> toResponse(h, today, today)).toList();
    }

    /** Active habits with weekCount for the week starting at {@code weekStart} (weekly review). */
    @Transactional(readOnly = true)
    public List<HabitResponse> forWeek(UUID userId, LocalDate weekStart) {
        LocalDate today = today(userId);
        return habits.findByUserIdAndArchivedOrderByCreatedAtAsc(userId, false).stream()
                .map(h -> toResponse(h, today, weekStart)).toList();
    }

    @Transactional
    public HabitResponse create(UUID userId, HabitRequest req) {
        if (req.name() == null) {
            throw ApiException.validation("name", "Name is required.");
        }
        Habit h = new Habit(userId, req.name().trim(), clock.instant());
        h.setSchedule(req.frequency() == null ? Habit.DAILY : req.frequency(), req.targetPerWeek());
        habits.save(h);
        LocalDate today = today(userId);
        return toResponse(h, today, today);
    }

    @Transactional
    public HabitResponse update(UUID userId, UUID id, HabitRequest req) {
        Habit h = load(userId, id);
        if (req.name() != null) h.setName(req.name().trim());
        if (req.frequency() != null || req.targetPerWeek() != null) {
            h.setSchedule(req.frequency() == null ? h.getFrequency() : req.frequency(),
                    req.targetPerWeek() == null ? h.getTargetPerWeek() : req.targetPerWeek());
        }
        if (req.archived() != null) h.setArchived(req.archived());
        LocalDate today = today(userId);
        return toResponse(h, today, today);
    }

    @Transactional
    public void delete(UUID userId, UUID id) {
        habits.delete(load(userId, id));
    }

    /** Marks the habit done (or not done) on a day. Days in the future are rejected. */
    @Transactional
    public HabitResponse check(UUID userId, UUID id, LocalDate date, boolean done) {
        Habit h = load(userId, id);
        LocalDate today = today(userId);
        if (date.isAfter(today)) {
            throw ApiException.validation("date", "A habit cannot be checked in for a future day.");
        }
        var existing = logs.findByHabitIdAndLogDate(h.getId(), date);
        if (done && existing.isEmpty()) {
            logs.saveAndFlush(new HabitLog(h.getId(), date));
        } else if (!done && existing.isPresent()) {
            logs.delete(existing.get());
            logs.flush();
        }
        return toResponse(h, today, today);
    }

    private Habit load(UUID userId, UUID id) {
        return habits.findByIdAndUserId(id, userId).orElseThrow(() -> ApiException.notFound("Habit"));
    }

    private LocalDate today(UUID userId) {
        return LocalDate.ofInstant(clock.instant(), users.zoneOf(userId));
    }

    private HabitResponse toResponse(Habit h, LocalDate today, LocalDate weekOf) {
        Set<LocalDate> done = logs.findByHabitId(h.getId()).stream().map(HabitLog::getLogDate)
                .collect(Collectors.toSet());
        Streaks.Result streak = h.isDaily()
                ? Streaks.daily(done, today)
                : Streaks.weekly(done, h.getTargetPerWeek(), today);
        LocalDate weekStart = Streaks.weekStart(weekOf);
        LocalDate weekEnd = weekStart.plusDays(6);
        int weekCount = (int) done.stream().filter(d -> !d.isBefore(weekStart) && !d.isAfter(weekEnd)).count();
        LocalDate recentFrom = today.minusDays(RECENT_DAYS - 1L);
        List<LocalDate> recent = done.stream().filter(d -> !d.isBefore(recentFrom)).sorted().toList();
        return new HabitResponse(h.getId(), h.getName(), h.getFrequency(), h.getTargetPerWeek(), h.isArchived(),
                done.contains(today), weekCount, streak.current(), streak.best(), h.isDaily() ? "days" : "weeks",
                today, recent);
    }
}
