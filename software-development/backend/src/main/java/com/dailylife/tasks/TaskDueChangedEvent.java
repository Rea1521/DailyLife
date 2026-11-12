package com.dailylife.tasks;

import java.time.Instant;
import java.util.UUID;

/** A task's due date changed or was removed (newDueAt null); relative reminders are recalculated (BR-10). */
public record TaskDueChangedEvent(UUID userId, UUID taskId, Instant newDueAt) {
}
