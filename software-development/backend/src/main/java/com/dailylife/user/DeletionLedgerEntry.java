package com.dailylife.user;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

/** SADS 8.4: proof that an account was deleted; holds only a SHA-256 of the email, no link to any user row. */
@Entity
@Table(name = "deletion_ledger")
class DeletionLedgerEntry {

    @Id
    @Column(name = "email_hash", length = 64)
    private String emailHash;

    @Column(name = "deleted_at", nullable = false)
    private Instant deletedAt;

    protected DeletionLedgerEntry() {
    }

    DeletionLedgerEntry(String emailHash, Instant deletedAt) {
        this.emailHash = emailHash;
        this.deletedAt = deletedAt;
    }
}
