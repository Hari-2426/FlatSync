package com.flatsync.messaging.repository;

import com.flatsync.messaging.entity.ConversationParticipant;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ConversationParticipantRepository extends JpaRepository<ConversationParticipant, UUID> {

    Optional<ConversationParticipant> findByConversationIdAndUserId(UUID conversationId, UUID userId);

    List<ConversationParticipant> findAllByConversationId(UUID conversationId);

    @Query("""
            SELECT cp FROM ConversationParticipant cp
            JOIN FETCH cp.user
            WHERE cp.conversation.id IN :conversationIds
            """)
    List<ConversationParticipant> findAllByConversationIdInWithUser(
            @Param("conversationIds") Collection<UUID> conversationIds
    );

    @Modifying(clearAutomatically = true)
    @Query("""
            UPDATE ConversationParticipant cp
            SET cp.lastDeliveredMessageSequence = :sequence, cp.updatedAt = CURRENT_TIMESTAMP
            WHERE cp.conversation.id = :conversationId
              AND cp.user.id = :userId
              AND cp.lastDeliveredMessageSequence < :sequence
            """)
    int advanceDeliveredSequence(
            @Param("conversationId") UUID conversationId,
            @Param("userId") UUID userId,
            @Param("sequence") long sequence
    );

    @Modifying(clearAutomatically = true)
    @Query("""
            UPDATE ConversationParticipant cp
            SET cp.lastReadMessageSequence = :sequence,
                cp.lastDeliveredMessageSequence = CASE
                    WHEN cp.lastDeliveredMessageSequence < :sequence THEN :sequence
                    ELSE cp.lastDeliveredMessageSequence
                END,
                cp.updatedAt = CURRENT_TIMESTAMP
            WHERE cp.conversation.id = :conversationId
              AND cp.user.id = :userId
              AND cp.lastReadMessageSequence < :sequence
            """)
    int advanceReadSequence(
            @Param("conversationId") UUID conversationId,
            @Param("userId") UUID userId,
            @Param("sequence") long sequence
    );
}
