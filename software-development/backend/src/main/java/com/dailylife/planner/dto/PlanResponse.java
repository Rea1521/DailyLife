package com.dailylife.planner.dto;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/** A proposed schedule. Nothing is saved until the user accepts it. */
public record PlanResponse(
        LocalDate date,
        Instant windowStart,
        Instant windowEnd,
        List<Block> blocks,
        List<Unscheduled> unscheduled) {

    /** late: the task could not be fitted before its due time. */
    public record Block(UUID taskId, String title, String priority, Instant startAt, Instant endAt, Instant dueAt,
                        boolean overdue, boolean late) {
    }

    public record Unscheduled(UUID taskId, String title, int minutes) {
    }
}
