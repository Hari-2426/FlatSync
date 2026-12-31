package com.flatsync.connection.repository;

import com.flatsync.connection.entity.ConnectionRequest;
import com.flatsync.connection.enums.ConnectionStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ConnectionRequestRepository extends JpaRepository<ConnectionRequest, UUID> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT c FROM ConnectionRequest c JOIN FETCH c.sender JOIN FETCH c.receiver WHERE c.id = :id")
    Optional<ConnectionRequest> findByIdForUpdate(@Param("id") UUID id);

    @Query("""
            SELECT c FROM ConnectionRequest c
            JOIN FETCH c.sender JOIN FETCH c.receiver
            WHERE c.userLowId = :low AND c.userHighId = :high
              AND c.status IN (com.flatsync.connection.enums.ConnectionStatus.PENDING,
                               com.flatsync.connection.enums.ConnectionStatus.ACCEPTED)
            """)
    Optional<ConnectionRequest> findActiveForPair(@Param("low") UUID low, @Param("high") UUID high);

    @Query("""
            SELECT c FROM ConnectionRequest c
            JOIN FETCH c.sender JOIN FETCH c.receiver
            WHERE (c.sender.id = :viewerId AND c.receiver.id IN :otherIds
                OR c.receiver.id = :viewerId AND c.sender.id IN :otherIds)
              AND c.status IN (com.flatsync.connection.enums.ConnectionStatus.PENDING,
                               com.flatsync.connection.enums.ConnectionStatus.ACCEPTED)
            """)
    List<ConnectionRequest> findActiveRelationshipsWith(
            @Param("viewerId") UUID viewerId,
            @Param("otherIds") List<UUID> otherIds
    );

    @Query(
            value = """
                    SELECT c FROM ConnectionRequest c
                    JOIN FETCH c.sender s
                    JOIN FETCH c.receiver r
                    WHERE r.id = :userId
                      AND c.status = com.flatsync.connection.enums.ConnectionStatus.PENDING
                      AND s.accountStatus = com.flatsync.user.enums.AccountStatus.ACTIVE
                    ORDER BY c.createdAt DESC
                    """,
            countQuery = """
                    SELECT COUNT(c) FROM ConnectionRequest c
                    JOIN c.sender s
                    WHERE c.receiver.id = :userId
                      AND c.status = com.flatsync.connection.enums.ConnectionStatus.PENDING
                      AND s.accountStatus = com.flatsync.user.enums.AccountStatus.ACTIVE
                    """
    )
    Page<ConnectionRequest> findReceivedPending(@Param("userId") UUID userId, Pageable pageable);

    @Query(
            value = """
                    SELECT c FROM ConnectionRequest c
                    JOIN FETCH c.sender s
                    JOIN FETCH c.receiver r
                    WHERE s.id = :userId
                      AND c.status = com.flatsync.connection.enums.ConnectionStatus.PENDING
                      AND r.accountStatus = com.flatsync.user.enums.AccountStatus.ACTIVE
                    ORDER BY c.createdAt DESC
                    """,
            countQuery = """
                    SELECT COUNT(c) FROM ConnectionRequest c
                    JOIN c.receiver r
                    WHERE c.sender.id = :userId
                      AND c.status = com.flatsync.connection.enums.ConnectionStatus.PENDING
                      AND r.accountStatus = com.flatsync.user.enums.AccountStatus.ACTIVE
                    """
    )
    Page<ConnectionRequest> findSentPending(@Param("userId") UUID userId, Pageable pageable);

    @Query(
            value = """
                    SELECT c FROM ConnectionRequest c
                    JOIN FETCH c.sender s
                    JOIN FETCH c.receiver r
                    WHERE (s.id = :userId OR r.id = :userId)
                      AND c.status = com.flatsync.connection.enums.ConnectionStatus.ACCEPTED
                      AND s.accountStatus = com.flatsync.user.enums.AccountStatus.ACTIVE
                      AND r.accountStatus = com.flatsync.user.enums.AccountStatus.ACTIVE
                    ORDER BY c.respondedAt DESC, c.updatedAt DESC
                    """,
            countQuery = """
                    SELECT COUNT(c) FROM ConnectionRequest c
                    JOIN c.sender s
                    JOIN c.receiver r
                    WHERE (s.id = :userId OR r.id = :userId)
                      AND c.status = com.flatsync.connection.enums.ConnectionStatus.ACCEPTED
                      AND s.accountStatus = com.flatsync.user.enums.AccountStatus.ACTIVE
                      AND r.accountStatus = com.flatsync.user.enums.AccountStatus.ACTIVE
                    """
    )
    Page<ConnectionRequest> findAcceptedConnections(@Param("userId") UUID userId, Pageable pageable);

    @Query("""
            SELECT COUNT(c) FROM ConnectionRequest c
            JOIN c.sender s
            WHERE c.receiver.id = :userId
              AND c.status = com.flatsync.connection.enums.ConnectionStatus.PENDING
              AND s.accountStatus = com.flatsync.user.enums.AccountStatus.ACTIVE
            """)
    long countReceivedPending(@Param("userId") UUID userId);

    @Query("""
            SELECT COUNT(c) FROM ConnectionRequest c
            JOIN c.receiver r
            WHERE c.sender.id = :userId
              AND c.status = com.flatsync.connection.enums.ConnectionStatus.PENDING
              AND r.accountStatus = com.flatsync.user.enums.AccountStatus.ACTIVE
            """)
    long countSentPending(@Param("userId") UUID userId);

    @Modifying
    @Query("""
            UPDATE ConnectionRequest c
            SET c.status = :newStatus, c.respondedAt = CURRENT_TIMESTAMP, c.updatedAt = CURRENT_TIMESTAMP
            WHERE c.userLowId = :low AND c.userHighId = :high
              AND c.status IN (com.flatsync.connection.enums.ConnectionStatus.PENDING,
                               com.flatsync.connection.enums.ConnectionStatus.ACCEPTED)
            """)
    int terminateActivePair(
            @Param("low") UUID low,
            @Param("high") UUID high,
            @Param("newStatus") ConnectionStatus newStatus
    );
}
