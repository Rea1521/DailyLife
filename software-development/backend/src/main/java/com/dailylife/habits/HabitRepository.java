package com.dailylife.habits;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

interface HabitRepository extends JpaRepository<Habit, UUID> {

    Optional<Habit> findByIdAndUserId(UUID id, UUID userId);

    List<Habit> findByUserIdOrderByCreatedAtAsc(UUID userId);

    List<Habit> findByUserIdAndArchivedOrderByCreatedAtAsc(UUID userId, boolean archived);
}
