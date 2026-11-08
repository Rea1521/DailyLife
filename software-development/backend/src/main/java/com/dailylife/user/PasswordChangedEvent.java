package com.dailylife.user;

import java.util.UUID;

/** Published after a password change or reset; the auth module revokes all sessions (BR-19). */
public record PasswordChangedEvent(UUID userId) {
}
