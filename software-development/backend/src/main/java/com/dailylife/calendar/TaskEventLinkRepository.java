package com.dailylife.calendar;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

interface TaskEventLinkRepository extends JpaRepository<TaskEventLink, TaskEventLink.Key> {

    @Query("select l from TaskEventLink l where l.key.eventId = :eventId")
    List<TaskEventLink> findByEventId(UUID eventId);

    @Query("select l from TaskEventLink l where l.key.taskId = :taskId")
    List<TaskEventLink> findByTaskId(UUID taskId);
}
