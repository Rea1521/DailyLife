package com.dailylife.planner;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/**
 * The scheduling rule behind "Plan my day" (FR-PLAN). Pure logic, no database:
 * tasks are placed, most important first, into the free time between the day's events.
 * A task due today is placed so it finishes before its due time when a gap allows; otherwise it is placed
 * in the first gap that fits and flagged late. A task that fits nowhere is returned as unscheduled.
 */
public final class DayPlanner {

    public record Interval(Instant start, Instant end) {
        Duration length() { return Duration.between(start, end); }
    }

    /** priorityRank: 3 high, 2 medium, 1 low. */
    public record Candidate(UUID taskId, int priorityRank, Instant dueAt, int minutes) {
    }

    public record Placement(UUID taskId, Instant start, Instant end, boolean late) {
    }

    public record Plan(List<Placement> placements, List<UUID> unscheduled) {
    }

    private DayPlanner() {
    }

    public static Plan plan(Instant windowStart, Instant windowEnd, List<Interval> busy, List<Candidate> candidates) {
        List<Interval> free = freeTime(windowStart, windowEnd, busy);
        List<Candidate> ordered = candidates.stream()
                .sorted(Comparator.comparingInt(Candidate::priorityRank).reversed()
                        .thenComparing(Candidate::dueAt, Comparator.nullsLast(Comparator.naturalOrder())))
                .toList();

        List<Placement> placements = new ArrayList<>();
        List<UUID> unscheduled = new ArrayList<>();
        for (Candidate c : ordered) {
            Duration need = Duration.ofMinutes(c.minutes());
            boolean hasDeadline = c.dueAt() != null && c.dueAt().isAfter(windowStart) && !c.dueAt().isAfter(windowEnd);
            int index = -1;
            boolean late = false;
            if (hasDeadline) {
                index = firstFit(free, need, c.dueAt());
                if (index < 0) {
                    index = firstFit(free, need, null);
                    late = index >= 0;
                }
            } else {
                index = firstFit(free, need, null);
            }
            if (index < 0) {
                unscheduled.add(c.taskId());
                continue;
            }
            Interval gap = free.get(index);
            Instant end = gap.start().plus(need);
            placements.add(new Placement(c.taskId(), gap.start(), end, late));
            if (end.isBefore(gap.end())) {
                free.set(index, new Interval(end, gap.end()));
            } else {
                free.remove(index);
            }
        }
        placements.sort(Comparator.comparing(Placement::start));
        return new Plan(placements, unscheduled);
    }

    /** The window minus the busy intervals, in time order. */
    static List<Interval> freeTime(Instant windowStart, Instant windowEnd, List<Interval> busy) {
        List<Interval> free = new ArrayList<>();
        if (!windowStart.isBefore(windowEnd)) return free;
        Instant cursor = windowStart;
        for (Interval b : busy.stream().sorted(Comparator.comparing(Interval::start)).toList()) {
            if (!b.end().isAfter(cursor)) continue;
            if (!b.start().isBefore(windowEnd)) break;
            if (b.start().isAfter(cursor)) free.add(new Interval(cursor, b.start()));
            cursor = b.end();
        }
        if (cursor.isBefore(windowEnd)) free.add(new Interval(cursor, windowEnd));
        return free;
    }

    private static int firstFit(List<Interval> free, Duration need, Instant finishBy) {
        for (int i = 0; i < free.size(); i++) {
            Interval gap = free.get(i);
            if (gap.length().compareTo(need) < 0) continue;
            if (finishBy == null || !gap.start().plus(need).isAfter(finishBy)) return i;
        }
        return -1;
    }
}
