package com.dailylife.user;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "app_user")
public class AppUser {

    public enum Status { ACTIVE, PENDING_DELETION }

    @Id
    private UUID id;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(nullable = false, length = 254)
    private String email;

    @Column(name = "password_hash", nullable = false, length = 100)
    private String passwordHash;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Status status = Status.ACTIVE;

    @Column(name = "deleted_at")
    private Instant deletedAt;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected AppUser() {
    }

    AppUser(String name, String email, String passwordHash, Instant now) {
        this.id = UUID.randomUUID();
        this.name = name;
        this.email = email;
        this.passwordHash = passwordHash;
        this.createdAt = now;
        this.updatedAt = now;
    }

    public UUID getId() { return id; }
    public String getName() { return name; }
    public String getEmail() { return email; }
    String getPasswordHash() { return passwordHash; }
    public Status getStatus() { return status; }
    public Instant getCreatedAt() { return createdAt; }

    void rename(String name, Instant now) { this.name = name; this.updatedAt = now; }
    void changeEmail(String email, Instant now) { this.email = email; this.updatedAt = now; }
    void changePasswordHash(String hash, Instant now) { this.passwordHash = hash; this.updatedAt = now; }

    Instant getDeletedAt() { return deletedAt; }

    void markPendingDeletion(Instant now) {
        this.status = Status.PENDING_DELETION;
        this.deletedAt = now;
        this.updatedAt = now;
    }

    void restore(Instant now) {
        this.status = Status.ACTIVE;
        this.deletedAt = null;
        this.updatedAt = now;
    }

    public boolean isActive() {
        return status == Status.ACTIVE;
    }
}
