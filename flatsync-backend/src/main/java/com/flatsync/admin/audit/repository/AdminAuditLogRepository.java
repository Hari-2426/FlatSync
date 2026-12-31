package com.flatsync.admin.audit.repository;

import com.flatsync.admin.audit.entity.AdminAuditLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface AdminAuditLogRepository extends JpaRepository<AdminAuditLog, UUID> {

    @Query("""
            SELECT l FROM AdminAuditLog l
            WHERE (:adminId IS NULL OR l.administratorId = :adminId)
              AND (:actionType IS NULL OR l.actionType = :actionType)
              AND (:targetType IS NULL OR l.targetType = :targetType)
              AND (:fromTs IS NULL OR l.createdAt >= :fromTs)
              AND (:toTs IS NULL OR l.createdAt <= :toTs)
            ORDER BY l.createdAt DESC
            """)
    Page<AdminAuditLog> search(
            @Param("adminId") UUID adminId,
            @Param("actionType") String actionType,
            @Param("targetType") String targetType,
            @Param("fromTs") Instant fromTs,
            @Param("toTs") Instant toTs,
            Pageable pageable
    );

    Page<AdminAuditLog> findByAdministratorIdOrderByCreatedAtDesc(UUID administratorId, Pageable pageable);

    List<AdminAuditLog> findTop10ByOrderByCreatedAtDesc();

    List<AdminAuditLog> findTop10ByAdministratorIdOrderByCreatedAtDesc(UUID administratorId);
}
