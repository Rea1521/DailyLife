package com.dailylife.goals;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

interface MilestoneRepository extends JpaRepository<Milestone, UUID> {

    List<Milestone> findByGoalIdOrderByCreatedAtAsc(UUID goalId);

    Optional<Milestone> findByIdAndGoalId(UUID id, UUID goalId);
}
