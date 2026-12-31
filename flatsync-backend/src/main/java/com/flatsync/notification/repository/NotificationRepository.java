package com.flatsync.notification.repository;

import com.flatsync.notification.entity.Notification;
import com.flatsync.notification.enums.NotificationCategory;
import com.flatsync.notification.enums.NotificationType;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface NotificationRepository extends JpaRepository<Notification, UUID> {

    @Query("""
            SELECT n FROM Notification n
            LEFT JOIN FETCH n.actor
            WHERE n.id = :id
              AND n.recipient.id = :recipientId
              AND n.deletedAt IS NULL
            """)
    Optional<Notification> findActiveByIdAndRecipient(@Param("id") UUID id, @Param("recipientId") UUID recipientId);

    boolean existsByRecipientIdAndDeduplicationKey(UUID recipientId, String deduplicationKey);

    @Query("""
            SELECT n FROM Notification n
            LEFT JOIN FETCH n.actor
            WHERE n.recipient.id = :recipientId
              AND n.groupKey = :groupKey
              AND n.notificationType = :type
              AND n.read = false
              AND n.deletedAt IS NULL
            ORDER BY n.updatedAt DESC
            """)
    List<Notification> findUnreadByGroup(
            @Param("recipientId") UUID recipientId,
            @Param("groupKey") String groupKey,
            @Param("type") NotificationType type,
            Pageable pageable
    );

    @Query("""
            SELECT n FROM Notification n
            LEFT JOIN FETCH n.actor
            WHERE n.recipient.id = :recipientId
              AND n.deletedAt IS NULL
              AND (:category IS NULL OR n.notificationCategory = :category)
              AND (:unreadOnly = false OR n.read = false)
              AND (
                CAST(:cursorTime AS timestamp) IS NULL
                OR n.updatedAt < :cursorTime
                OR (n.updatedAt = :cursorTime AND n.id < :cursorId)
              )
            ORDER BY n.updatedAt DESC, n.id DESC
            """)
    List<Notification> findFeed(
            @Param("recipientId") UUID recipientId,
            @Param("category") NotificationCategory category,
            @Param("unreadOnly") boolean unreadOnly,
            @Param("cursorTime") Instant cursorTime,
            @Param("cursorId") UUID cursorId,
            Pageable pageable
    );

    @Query("""
            SELECT COUNT(n) FROM Notification n
            WHERE n.recipient.id = :recipientId
              AND n.read = false
              AND n.deletedAt IS NULL
            """)
    long countUnread(@Param("recipientId") UUID recipientId);

    @Query("""
            SELECT n.notificationCategory, COUNT(n) FROM Notification n
            WHERE n.recipient.id = :recipientId
              AND n.read = false
              AND n.deletedAt IS NULL
            GROUP BY n.notificationCategory
            """)
    List<Object[]> countUnreadByCategory(@Param("recipientId") UUID recipientId);

    @Modifying
    @Query("""
            UPDATE Notification n
            SET n.read = true, n.readAt = :readAt, n.updatedAt = :readAt, n.version = n.version + 1
            WHERE n.recipient.id = :recipientId
              AND n.read = false
              AND n.deletedAt IS NULL
              AND n.updatedAt <= :beforeTime
            """)
    int markAllReadBefore(
            @Param("recipientId") UUID recipientId,
            @Param("beforeTime") Instant beforeTime,
            @Param("readAt") Instant readAt
    );

    @Query("""
            SELECT n FROM Notification n
            WHERE n.recipient.id = :recipientId
              AND n.referenceType = :refType
              AND n.referenceId = :refId
              AND n.notificationType IN :types
              AND n.read = false
              AND n.deletedAt IS NULL
            """)
    List<Notification> findUnreadByReferenceAndTypes(
            @Param("recipientId") UUID recipientId,
            @Param("refType") String refType,
            @Param("refId") UUID refId,
            @Param("types") List<NotificationType> types
    );

    @Modifying
    @Query("""
            UPDATE Notification n
            SET n.deletedAt = :deletedAt, n.updatedAt = :deletedAt, n.version = n.version + 1
            WHERE n.recipient.id = :recipientId
              AND n.read = true
              AND n.deletedAt IS NULL
            """)
    int softDeleteAllRead(
            @Param("recipientId") UUID recipientId,
            @Param("deletedAt") Instant deletedAt
    );
}
