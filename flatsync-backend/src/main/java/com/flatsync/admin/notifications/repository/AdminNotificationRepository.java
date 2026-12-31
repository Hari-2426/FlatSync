package com.flatsync.admin.notifications.repository;

import com.flatsync.admin.notifications.entity.AdminNotification;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.UUID;

public interface AdminNotificationRepository extends JpaRepository<AdminNotification, UUID> {
    Page<AdminNotification> findByAdministratorIdOrderByCreatedAtDesc(UUID administratorId, Pageable pageable);
    long countByAdministratorIdAndReadFalse(UUID administratorId);

    @Modifying
    @Query("UPDATE AdminNotification n SET n.read = true, n.readAt = :now WHERE n.administratorId = :adminId AND n.read = false")
    int markAllRead(@Param("adminId") UUID adminId, @Param("now") Instant now);
}
