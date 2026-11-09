package com.dailylife.tasks.dto;

import java.time.OffsetDateTime;
import java.util.UUID;

/** Query parameters for GET /tasks (FR-TASK-09). All are optional and combine with AND. */
public record TaskFilter(
        String status,
        String priority,
        UUID categoryId,
        OffsetDateTime dueFrom,
        OffsetDateTime dueTo,
        String q,
        UUID parentId,
        Boolean overdue) {
}
