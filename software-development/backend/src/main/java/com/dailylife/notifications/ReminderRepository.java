package com.dailylife.notifications;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

interface ReminderRepository extends JpaRepository<Reminder, UUID> {

    Optional<Reminder> findByIdAndUserId(UUID id, UUID userId);

    List<Reminder> findByTaskId(UUID taskId);

    List<Reminder> findByEventId(UUID eventId);

    List<Reminder> findByUserIdAndStatus(UUID userId, ReminderStatus status);

    @Query("select r from Reminder r where r.userId = :userId order by r.createdAt")
    List<Reminder> findAllOfUser(UUID userId);

    @Query("select r from Reminder r where r.userId = :userId and r.status = com.dailylife.notifications.ReminderStatus.PENDING "
            + "order by r.remindAt asc")
    List<Reminder> findUpcoming(UUID userId, org.springframework.data.domain.Pageable page);

    /**
     * BR-11 / DEC-05: claims due reminders with a row lock; a second API instance skips the rows already claimed.
     * Due = pending and (next retry or scheduled time) has passed.
     */
    @Query(value = "select * from reminder where status = 'PENDING' "
            + "and coalesce(next_attempt_at, remind_at) <= :now "
            + "order by remind_at limit :batch for update skip locked", nativeQuery = true)
    List<Reminder> claimDue(Instant now, int batch);

    /** When the timer should next wake up (DEC-05). */
    @Query("select min(coalesce(r.nextAttemptAt, r.remindAt)) from Reminder r "
            + "where r.status = com.dailylife.notifications.ReminderStatus.PENDING")
    Optional<Instant> nextDueAt();
}
