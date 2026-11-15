package com.dailylife.habits;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

interface HabitLogRepository extends JpaRepository<HabitLog, UUID> {

    List<HabitLog> findByHabitId(UUID habitId);

    Optional<HabitLog> findByHabitIdAndLogDate(UUID habitId, LocalDate logDate);
}
