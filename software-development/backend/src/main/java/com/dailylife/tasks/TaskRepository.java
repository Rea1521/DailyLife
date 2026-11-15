package com.dailylife.tasks;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;

interface TaskRepository extends JpaRepository<Task, UUID>, JpaSpecificationExecutor<Task> {

    Optional<Task> findByIdAndUserId(UUID id, UUID userId);

    List<Task> findByParentTaskIdAndUserIdOrderByCreatedAtAsc(UUID parentTaskId, UUID userId);

    List<Task> findByParentTaskIdInOrderByCreatedAtAsc(List<UUID> parentIds);

    List<Task> findBySeriesIdAndUserId(UUID seriesId, UUID userId);

    /** Full-text search (DEC-06); returns matching task IDs for one user. */
    @Query(value = "select t.id from task t where t.user_id = :userId "
            + "and t.search_vector @@ plainto_tsquery('simple', :q)", nativeQuery = true)
    List<UUID> searchIds(UUID userId, String q);

    /** Top-level tasks due in [from, to) that are not cancelled. */
    @Query("select t from Task t where t.userId = :userId and t.parentTaskId is null and t.dueAt >= :from "
            + "and t.dueAt < :to and t.status <> com.dailylife.tasks.TaskStatus.CANCELLED order by t.dueAt asc")
    List<Task> findDueBetween(UUID userId, Instant from, Instant to);

    List<Task> findByGoalIdAndUserIdOrderByCreatedAtAsc(UUID goalId, UUID userId);

    /** Top-level tasks completed in [from, to), oldest first (weekly review). */
    @Query("select t from Task t where t.userId = :userId and t.parentTaskId is null and t.completedAt >= :from "
            + "and t.completedAt < :to and t.status = com.dailylife.tasks.TaskStatus.COMPLETED "
            + "order by t.completedAt asc")
    List<Task> findCompletedBetween(UUID userId, Instant from, Instant to);

    /** Open top-level tasks due before {@code before}. */
    @Query("select t from Task t where t.userId = :userId and t.parentTaskId is null and t.dueAt < :before "
            + "and t.status in (com.dailylife.tasks.TaskStatus.TODO, com.dailylife.tasks.TaskStatus.IN_PROGRESS) "
            + "order by t.dueAt asc")
    List<Task> findOverdue(UUID userId, Instant before);
}
