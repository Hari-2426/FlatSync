package com.flatsync.admin.moderation.repository;

import com.flatsync.admin.moderation.entity.ModerationAction;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface ModerationActionRepository extends JpaRepository<ModerationAction, UUID> {

    @Query("""
            SELECT a FROM ModerationAction a
            WHERE (:targetType IS NULL OR a.targetType = :targetType)
              AND (:actionType IS NULL OR a.actionType = :actionType)
              AND (:status IS NULL OR a.status = :status)
            ORDER BY a.createdAt DESC
            """)
    Page<ModerationAction> search(
            @Param("targetType") String targetType,
            @Param("actionType") String actionType,
            @Param("status") String status,
            Pageable pageable
    );

    List<ModerationAction> findByTargetTypeAndTargetIdOrderByCreatedAtDesc(String targetType, UUID targetId);
}
