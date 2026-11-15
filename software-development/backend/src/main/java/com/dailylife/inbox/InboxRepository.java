package com.dailylife.inbox;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

interface InboxRepository extends JpaRepository<InboxItem, UUID> {

    Optional<InboxItem> findByIdAndUserId(UUID id, UUID userId);

    List<InboxItem> findByUserIdAndProcessedAtIsNullOrderByCreatedAtDesc(UUID userId);

    List<InboxItem> findByUserIdOrderByCreatedAtAsc(UUID userId);

    long countByUserIdAndProcessedAtIsNull(UUID userId);
}
