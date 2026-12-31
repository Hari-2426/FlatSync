package com.flatsync.messaging.repository;

import com.flatsync.messaging.entity.Conversation;
import com.flatsync.messaging.enums.ConversationType;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ConversationRepository extends JpaRepository<Conversation, UUID> {

    @Query("""
            SELECT c FROM Conversation c
            LEFT JOIN FETCH c.listing
            LEFT JOIN FETCH c.enquiryInitiator
            WHERE c.id = :id
            """)
    Optional<Conversation> findByIdWithDetails(@Param("id") UUID id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT c FROM Conversation c WHERE c.id = :id")
    Optional<Conversation> findByIdForUpdate(@Param("id") UUID id);

    @Query("""
            SELECT c FROM Conversation c
            WHERE c.conversationType = :type
              AND c.userLowId = :lowId
              AND c.userHighId = :highId
            """)
    Optional<Conversation> findFlatmateConversation(
            @Param("type") ConversationType type,
            @Param("lowId") UUID lowId,
            @Param("highId") UUID highId
    );

    @Query("""
            SELECT c FROM Conversation c
            LEFT JOIN FETCH c.listing
            LEFT JOIN FETCH c.enquiryInitiator
            WHERE c.conversationType = :type
              AND c.listing.id = :listingId
              AND c.userLowId = :lowId
              AND c.userHighId = :highId
            """)
    Optional<Conversation> findPropertyEnquiry(
            @Param("type") ConversationType type,
            @Param("listingId") UUID listingId,
            @Param("lowId") UUID lowId,
            @Param("highId") UUID highId
    );

    @Query("""
            SELECT c FROM Conversation c
            LEFT JOIN FETCH c.listing
            LEFT JOIN FETCH c.enquiryInitiator
            WHERE c.userLowId = :userId OR c.userHighId = :userId
            ORDER BY COALESCE(c.lastMessageAt, c.updatedAt) DESC
            """)
    List<Conversation> findAllForUser(@Param("userId") UUID userId);

    @Query("""
            SELECT DISTINCT CASE WHEN c.userLowId = :userId THEN c.userHighId ELSE c.userLowId END
            FROM Conversation c
            WHERE c.userLowId = :userId OR c.userHighId = :userId
            """)
    List<UUID> findPeerUserIds(@Param("userId") UUID userId);
}
