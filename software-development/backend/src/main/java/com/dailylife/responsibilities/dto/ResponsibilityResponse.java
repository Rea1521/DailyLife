package com.dailylife.responsibilities.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** nextDueAt is null once a one-off responsibility is done (or its task was deleted). */
public record ResponsibilityResponse(
        UUID id,
        String name,
        String category,
        BigDecimal amount,
        String notes,
        UUID taskId,
        Instant nextDueAt,
        boolean overdue,
        String rrule,
        Instant lastDoneAt,
        List<HistoryEntry> history) {

    public record HistoryEntry(Instant dueAt, Instant closedAt, boolean skipped) {
    }
}
