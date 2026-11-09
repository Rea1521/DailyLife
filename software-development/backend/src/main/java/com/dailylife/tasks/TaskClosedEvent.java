package com.dailylife.tasks;

import java.util.UUID;

/** Published when a task is completed, skipped or deleted; the reminders module cancels its reminders (BR-13). */
public record TaskClosedEvent(UUID userId, UUID taskId) {
}
