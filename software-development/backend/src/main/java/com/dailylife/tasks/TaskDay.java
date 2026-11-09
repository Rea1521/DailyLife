package com.dailylife.tasks;

import com.dailylife.tasks.dto.TaskResponse;
import java.util.List;

/** What the dashboard needs about tasks for one day in the user's timezone (FR-DASH-02, FR-DASH-04). */
public record TaskDay(
        List<TaskResponse> dueToday,
        List<TaskResponse> overdue,
        int dueTodayCount,
        int completedTodayCount,
        int overdueCount) {
}
