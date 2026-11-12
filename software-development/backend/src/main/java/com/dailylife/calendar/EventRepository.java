package com.dailylife.calendar;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

interface EventRepository extends JpaRepository<Event, UUID> {

    List<Event> findByUserId(UUID userId);

    @Query("select e from Event e where e.id = :id and e.userId = :userId and e.recurrenceParentId is null")
    Optional<Event> findMaster(UUID id, UUID userId);

    /** Single (non-repeating) events overlapping [from, to). */
    @Query("select e from Event e where e.userId = :userId and e.recurrenceParentId is null and e.rrule is null "
            + "and e.startAt < :to and e.endAt > :from")
    List<Event> findSinglesOverlapping(UUID userId, Instant from, Instant to);

    /** Repeating series that start before the end of the window. */
    @Query("select e from Event e where e.userId = :userId and e.recurrenceParentId is null and e.rrule is not null "
            + "and e.startAt < :to")
    List<Event> findSeriesStartingBefore(UUID userId, Instant to);

    @Query("select e from Event e where e.recurrenceParentId in :parentIds")
    List<Event> findExceptions(Collection<UUID> parentIds);

    @Query("select e from Event e where e.recurrenceParentId = :parentId and e.recurrenceId = :recurrenceId")
    Optional<Event> findException(UUID parentId, Instant recurrenceId);

    @Modifying
    @Query("delete from Event e where e.recurrenceParentId = :parentId")
    int deleteAllExceptions(UUID parentId);

    @Modifying
    @Query("delete from Event e where e.recurrenceParentId = :parentId and e.recurrenceId >= :from")
    int deleteExceptionsFrom(UUID parentId, Instant from);
}
