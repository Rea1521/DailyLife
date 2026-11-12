package com.dailylife.dashboard;

import com.dailylife.calendar.dto.EventResponse;
import com.dailylife.notes.dto.NoteResponse;
import com.dailylife.notifications.dto.ReminderResponse;
import com.dailylife.tasks.dto.TaskResponse;
import java.time.LocalDate;
import java.util.List;

/**
 * GET /dashboard/today (FR-DASH-01..08). "Today" is the user's local date (BR-16).
 * If a section cannot be loaded it is null, listed in {@code unavailable}, and {@code partial} is true (SADS 8.5).
 */
public record DashboardResponse(
        LocalDate date,
        String timezone,
        TaskCounts tasks,
        List<TaskResponse> todayTasks,
        List<TaskResponse> overdueTasks,
        List<EventResponse> upcomingEvents,
        List<ReminderResponse> upcomingReminders,
        List<NoteResponse> pinnedNotes,
        boolean partial,
        List<String> unavailable) {

    public record TaskCounts(int dueToday, int completedToday, int remainingToday, int overdue) {
    }
}
