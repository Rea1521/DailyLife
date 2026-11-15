package com.dailylife.review.dto;

import com.dailylife.calendar.dto.EventResponse;
import com.dailylife.goals.dto.GoalResponse;
import com.dailylife.habits.dto.HabitResponse;
import com.dailylife.responsibilities.dto.ResponsibilityResponse;
import com.dailylife.tasks.dto.TaskResponse;
import java.time.LocalDate;
import java.util.List;

/**
 * Weekly life review (FR-REVIEW) for the week weekStart (Monday) to weekEnd (Sunday), in the user's timezone.
 * completedByDay has 7 numbers, Monday first.
 */
public record WeeklyReviewResponse(
        LocalDate weekStart,
        LocalDate weekEnd,
        boolean currentWeek,
        int completedCount,
        int previousWeekCompletedCount,
        List<Integer> completedByDay,
        List<TaskResponse> completed,
        List<TaskResponse> slipped,
        List<TaskResponse> upcoming,
        int eventCount,
        List<EventResponse> nextWeekEvents,
        List<HabitResponse> habits,
        List<GoalResponse> goals,
        List<ResponsibilityResponse> responsibilitiesDue,
        long inboxWaiting) {
}
