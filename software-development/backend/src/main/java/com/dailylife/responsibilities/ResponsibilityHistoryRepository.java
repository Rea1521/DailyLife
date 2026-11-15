package com.dailylife.responsibilities;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

interface ResponsibilityHistoryRepository extends JpaRepository<ResponsibilityHistory, UUID> {

    List<ResponsibilityHistory> findTop12ByResponsibilityIdOrderByClosedAtDesc(UUID responsibilityId);
}
