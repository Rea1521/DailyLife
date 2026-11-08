package com.dailylife.auth;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/** A single-use refresh token, stored only as a SHA-256 hash (NFR-03, BR-18). */
@Entity
@Table(name = "refresh_token")
class RefreshToken {

    @Id
    private UUID id;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(name = "family_id", nullable = false)
    private UUID familyId;

    @Column(name = "token_hash", nullable = false, unique = true, length = 64)
    private String tokenHash;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    @Column(name = "used_at")
    private Instant usedAt;

    @Column(name = "revoked_at")
    private Instant revokedAt;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected RefreshToken() {
    }

    RefreshToken(UUID userId, UUID familyId, String tokenHash, Instant now, Instant expiresAt) {
        this.id = UUID.randomUUID();
        this.userId = userId;
        this.familyId = familyId;
        this.tokenHash = tokenHash;
        this.createdAt = now;
        this.expiresAt = expiresAt;
    }

    UUID getUserId() { return userId; }
    UUID getFamilyId() { return familyId; }
    boolean isUsed() { return usedAt != null; }
    boolean isRevoked() { return revokedAt != null; }
    boolean isExpired(Instant now) { return !now.isBefore(expiresAt); }

    void markUsed(Instant now) { this.usedAt = now; }
    void revoke(Instant now) { if (revokedAt == null) this.revokedAt = now; }
}
