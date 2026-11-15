package com.dailylife.habits;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

/**
 * Streak rules (FR-HAB). Daily habit: consecutive days done; today not being done yet does not break the
 * streak. Weekly habit: consecutive weeks (Monday to Sunday) that reached the target; the current week not
 * having reached it yet does not break the streak.
 */
public final class Streaks {

    public record Result(int current, int best) {
    }

    private Streaks() {
    }

    public static LocalDate weekStart(LocalDate date) {
        return date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
    }

    public static Result daily(Set<LocalDate> done, LocalDate today) {
        int current = 0;
        LocalDate day = done.contains(today) ? today : today.minusDays(1);
        while (done.contains(day)) {
            current++;
            day = day.minusDays(1);
        }
        int best = 0;
        int run = 0;
        LocalDate previous = null;
        for (LocalDate d : new TreeSet<>(done)) {
            run = previous != null && previous.plusDays(1).equals(d) ? run + 1 : 1;
            best = Math.max(best, run);
            previous = d;
        }
        return new Result(current, Math.max(best, current));
    }

    public static Result weekly(Set<LocalDate> done, int targetPerWeek, LocalDate today) {
        Map<LocalDate, Integer> perWeek = new TreeMap<>();
        for (LocalDate d : done) {
            perWeek.merge(weekStart(d), 1, Integer::sum);
        }
        LocalDate thisWeek = weekStart(today);
        int current = 0;
        LocalDate week = met(perWeek, thisWeek, targetPerWeek) ? thisWeek : thisWeek.minusWeeks(1);
        while (met(perWeek, week, targetPerWeek)) {
            current++;
            week = week.minusWeeks(1);
        }
        int best = 0;
        int run = 0;
        LocalDate previous = null;
        for (Map.Entry<LocalDate, Integer> e : perWeek.entrySet()) {
            if (e.getValue() < targetPerWeek) {
                continue;
            }
            run = previous != null && previous.plusWeeks(1).equals(e.getKey()) ? run + 1 : 1;
            best = Math.max(best, run);
            previous = e.getKey();
        }
        return new Result(current, Math.max(best, current));
    }

    private static boolean met(Map<LocalDate, Integer> perWeek, LocalDate week, int target) {
        return perWeek.getOrDefault(week, 0) >= target;
    }
}
