package com.dailylife.notes;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

interface NoteRepository extends JpaRepository<Note, UUID> {

    Optional<Note> findByIdAndUserId(UUID id, UUID userId);

    /** BR-15: pinned first, then most recently updated. */
    @Query("select n from Note n where n.userId = :userId and (:pinnedOnly = false or n.pinned = true) "
            + "order by n.pinned desc, n.updatedAt desc")
    Page<Note> list(UUID userId, boolean pinnedOnly, Pageable pageable);

    @Query("select n from Note n where n.userId = :userId and n.id in :ids order by n.pinned desc, n.updatedAt desc")
    Page<Note> listByIds(UUID userId, List<UUID> ids, Pageable pageable);

    @Query(value = "select n.id from note n where n.user_id = :userId "
            + "and n.search_vector @@ plainto_tsquery('simple', :q)", nativeQuery = true)
    List<UUID> searchIds(UUID userId, String q);
}
