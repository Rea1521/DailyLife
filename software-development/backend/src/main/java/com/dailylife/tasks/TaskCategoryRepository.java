package com.dailylife.tasks;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

interface TaskCategoryRepository extends JpaRepository<TaskCategory, UUID> {

    List<TaskCategory> findByUserIdOrderByNameAsc(UUID userId);

    Optional<TaskCategory> findByIdAndUserId(UUID id, UUID userId);

    @Query("select c from TaskCategory c where c.userId = :userId and lower(c.name) = lower(:name)")
    List<TaskCategory> findByName(UUID userId, String name);
}
