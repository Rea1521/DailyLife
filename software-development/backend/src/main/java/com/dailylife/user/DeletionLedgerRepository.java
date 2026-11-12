package com.dailylife.user;

import org.springframework.data.jpa.repository.JpaRepository;

interface DeletionLedgerRepository extends JpaRepository<DeletionLedgerEntry, String> {
}
