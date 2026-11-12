package com.dailylife.user;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

interface UserRepository extends JpaRepository<AppUser, UUID> {

    @Query("select u from AppUser u where lower(u.email) = lower(:email)")
    Optional<AppUser> findByEmailIgnoreCase(String email);

    @Query("select count(u) > 0 from AppUser u where lower(u.email) = lower(:email)")
    boolean existsByEmailIgnoreCase(String email);

    @Query("select u from AppUser u where u.status = com.dailylife.user.AppUser.Status.PENDING_DELETION "
            + "and u.deletedAt < :cutoff")
    java.util.List<AppUser> findPendingDeletionBefore(java.time.Instant cutoff);
}
