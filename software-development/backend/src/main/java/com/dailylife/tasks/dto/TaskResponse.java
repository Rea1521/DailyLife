package com.dailylife.tasks.dto;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record TaskResponse(
        UUID id,
        String title,
        String description,
        String priority,
        String status,
        Instant dueAt,
        boolean overdue,
        Instant completedAt,
        UUID categoryId,
        UUID parentTaskId,
        String rrule,
        UUID seriesId,
        Boolean skipped,
        List<TaskResponse> subtasks,
        Instant createdAt,
        Instant updatedAt,
        UUID goalId,
        Integer estimatedMinutes) {
}
