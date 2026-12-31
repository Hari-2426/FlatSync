package com.flatsync.messaging.repository;

import com.flatsync.messaging.entity.Message;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface MessageRepository extends JpaRepository<Message, UUID> {

    @Query("""
            SELECT m FROM Message m
            JOIN FETCH m.sender
            WHERE m.sender.id = :senderId AND m.clientMessageId = :clientMessageId
            """)
    Optional<Message> findBySenderIdAndClientMessageId(
            @Param("senderId") UUID senderId,
            @Param("clientMessageId") UUID clientMessageId
    );

    @Query("""
            SELECT m FROM Message m
            JOIN FETCH m.sender
            WHERE m.id IN :ids
            """)
    List<Message> findAllByIdInWithSender(@Param("ids") Collection<UUID> ids);

    @Query("""
            SELECT m FROM Message m
            JOIN FETCH m.sender
            WHERE m.conversation.id = :conversationId
            ORDER BY m.messageSequence DESC
            """)
    List<Message> findLatest(
            @Param("conversationId") UUID conversationId,
            Pageable pageable
    );

    @Query("""
            SELECT m FROM Message m
            JOIN FETCH m.sender
            WHERE m.conversation.id = :conversationId
              AND m.messageSequence < :beforeSequence
            ORDER BY m.messageSequence DESC
            """)
    List<Message> findBeforeSequence(
            @Param("conversationId") UUID conversationId,
            @Param("beforeSequence") long beforeSequence,
            Pageable pageable
    );

    @Query("""
            SELECT m FROM Message m
            JOIN FETCH m.sender
            WHERE m.conversation.id = :conversationId
              AND m.messageSequence > :afterSequence
            ORDER BY m.messageSequence ASC
            """)
    List<Message> findAfterSequence(
            @Param("conversationId") UUID conversationId,
            @Param("afterSequence") long afterSequence,
            Pageable pageable
    );

    long countByConversationIdAndSenderId(UUID conversationId, UUID senderId);

    @Query("""
            SELECT COUNT(m) FROM Message m
            WHERE m.conversation.id = :conversationId
              AND m.sender.id <> :userId
              AND m.messageSequence > :lastReadSeq
            """)
    long countUnreadInConversation(
            @Param("conversationId") UUID conversationId,
            @Param("userId") UUID userId,
            @Param("lastReadSeq") long lastReadSeq
    );

    @Query("""
            SELECT m.conversation.id, COUNT(m)
            FROM Message m
            JOIN ConversationParticipant cp
              ON cp.conversation.id = m.conversation.id AND cp.user.id = :userId
            WHERE m.conversation.id IN :conversationIds
              AND m.sender.id <> :userId
              AND m.messageSequence > cp.lastReadMessageSequence
            GROUP BY m.conversation.id
            """)
    List<Object[]> countUnreadBatch(
            @Param("userId") UUID userId,
            @Param("conversationIds") Collection<UUID> conversationIds
    );

    @Query("""
            SELECT COUNT(m)
            FROM Message m
            JOIN ConversationParticipant cp
              ON cp.conversation.id = m.conversation.id AND cp.user.id = :userId
            WHERE m.sender.id <> :userId
              AND m.messageSequence > cp.lastReadMessageSequence
            """)
    long countTotalUnread(@Param("userId") UUID userId);

    @Query("""
            SELECT DISTINCT m.conversation.id
            FROM Message m
            WHERE m.conversation.id IN :conversationIds
              AND LOWER(m.content) LIKE LOWER(CONCAT('%', :query, '%'))
            """)
    List<UUID> findConversationIdsMatchingContent(
            @Param("conversationIds") Collection<UUID> conversationIds,
            @Param("query") String query
    );
}
