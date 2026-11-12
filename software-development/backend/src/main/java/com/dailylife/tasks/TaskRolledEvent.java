package com.dailylife.tasks;

import java.time.Instant;
import java.util.UUID;

/** A repeating task moved on to its next occurrence; reminders follow it (TC-R14). */
public record TaskRolledEvent(UUID userId, UUID fromTaskId, UUID toTaskId, Instant newDueAt) {
}
