package com.dailylife.user;

import java.time.Instant;
import java.util.UUID;

/** SADS 8.4 step 1: sessions are revoked, reminders cancelled and a restore link emailed. */
public record AccountDeletionRequestedEvent(UUID userId, Instant purgeAfter) {
}
