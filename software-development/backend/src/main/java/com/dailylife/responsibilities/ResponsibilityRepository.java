package com.dailylife.responsibilities;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

interface ResponsibilityRepository extends JpaRepository<Responsibility, UUID> {

    Optional<Responsibility> findByIdAndUserId(UUID id, UUID userId);

    List<Responsibility> findByUserIdOrderByCreatedAtAsc(UUID userId);

    Optional<Responsibility> findByTaskId(UUID taskId);
}
