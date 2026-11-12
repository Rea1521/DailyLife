package com.dailylife.notifications;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

interface NotificationRepository extends JpaRepository<Notification, UUID> {

    Optional<Notification> findByIdAndUserId(UUID id, UUID userId);

    @Query("select n from Notification n where n.userId = :userId "
            + "and n.channel = com.dailylife.notifications.Notification.Channel.IN_APP "
            + "and (:unreadOnly = false or n.readAt is null) order by n.createdAt desc")
    Page<Notification> inbox(UUID userId, boolean unreadOnly, Pageable page);

    @Query("select count(n) > 0 from Notification n where n.reminderId = :reminderId and n.channel = :channel "
            + "and n.scheduledFor = :scheduledFor")
    boolean alreadyDelivered(UUID reminderId, Notification.Channel channel, Instant scheduledFor);

    @Query("select count(n) from Notification n where n.userId = :userId "
            + "and n.channel = com.dailylife.notifications.Notification.Channel.IN_APP and n.readAt is null")
    long unreadCount(UUID userId);

    @Modifying
    @Query("update Notification n set n.readAt = :now where n.userId = :userId and n.readAt is null "
            + "and n.channel = com.dailylife.notifications.Notification.Channel.IN_APP")
    int markAllRead(UUID userId, Instant now);
}
