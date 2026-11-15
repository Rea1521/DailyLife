package com.dailylife.habits.dto;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/** recentDates: the days done in the last 5 weeks, for the check-in strip. */
public record HabitResponse(
        UUID id,
        String name,
        String frequency,
        int targetPerWeek,
        boolean archived,
        boolean doneToday,
        int weekCount,
        int currentStreak,
        int bestStreak,
        String streakUnit,
        LocalDate today,
        List<LocalDate> recentDates) {
}
