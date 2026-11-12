package com.dailylife.auth;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/**
 * Single-use emailed token, stored hashed: a password reset (30 minutes, FR-AUTH-06) or an account restore
 * link (30 days, SADS 8.4).
 */
@Entity
@Table(name = "password_reset_token")
class PasswordResetToken {

    @Id
    private UUID id;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(name = "token_hash", nullable = false, unique = true, length = 64)
    private String tokenHash;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    @Column(name = "used_at")
    private Instant usedAt;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(nullable = false, length = 20)
    private String purpose = PASSWORD_RESET;

    static final String PASSWORD_RESET = "PASSWORD_RESET";
    static final String ACCOUNT_RESTORE = "ACCOUNT_RESTORE";

    protected PasswordResetToken() {
    }

    PasswordResetToken(UUID userId, String tokenHash, Instant now, Instant expiresAt) {
        this(userId, tokenHash, now, expiresAt, PASSWORD_RESET);
    }

    PasswordResetToken(UUID userId, String tokenHash, Instant now, Instant expiresAt, String purpose) {
        this.id = UUID.randomUUID();
        this.userId = userId;
        this.tokenHash = tokenHash;
        this.createdAt = now;
        this.expiresAt = expiresAt;
        this.purpose = purpose;
    }

    String getPurpose() { return purpose; }

    UUID getUserId() { return userId; }
    boolean isUsable(Instant now) { return usedAt == null && now.isBefore(expiresAt); }
    void markUsed(Instant now) { this.usedAt = now; }
}
