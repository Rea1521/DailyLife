package com.dailylife.goals.dto;

import com.dailylife.tasks.dto.TaskResponse;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/** progress is 0 to 100: finished milestones and completed linked tasks out of all of them. */
public record GoalResponse(
        UUID id,
        String title,
        String description,
        LocalDate targetDate,
        String status,
        int progress,
        int stepsDone,
        int stepsTotal,
        List<MilestoneResponse> milestones,
        List<TaskResponse> tasks,
        Instant createdAt,
        Instant updatedAt) {
}
