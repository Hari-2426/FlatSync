package com.flatsync.settlement.repository;

import com.flatsync.settlement.entity.Settlement;
import com.flatsync.settlement.enums.SettlementStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface SettlementRepository extends JpaRepository<Settlement, UUID> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT s FROM Settlement s WHERE s.id = :id")
    Optional<Settlement> findByIdForUpdate(@Param("id") UUID id);

    @Query("""
            SELECT s FROM Settlement s
            JOIN FETCH s.household
            JOIN FETCH s.sender
            JOIN FETCH s.receiver
            WHERE s.id = :id
            """)
    Optional<Settlement> findByIdWithUsers(@Param("id") UUID id);

    @Query("""
            SELECT s FROM Settlement s
            JOIN FETCH s.sender
            JOIN FETCH s.receiver
            WHERE s.household.id = :householdId
              AND (s.sender.id = :userId OR s.receiver.id = :userId)
            ORDER BY CASE WHEN s.status = 'PENDING_CONFIRMATION' THEN 0 ELSE 1 END,
                     s.createdAt DESC
            """)
    List<Settlement> findForUserInHousehold(@Param("householdId") UUID householdId, @Param("userId") UUID userId);

    @Query("""
            SELECT s FROM Settlement s
            JOIN FETCH s.sender
            JOIN FETCH s.receiver
            WHERE s.household.id = :householdId
              AND s.status = 'PENDING_CONFIRMATION'
            """)
    List<Settlement> findPendingByHouseholdId(@Param("householdId") UUID householdId);

    @Query("""
            SELECT COALESCE(SUM(s.amount), 0) FROM Settlement s
            WHERE s.household.id = :householdId
              AND s.sender.id = :senderId
              AND s.receiver.id = :receiverId
              AND s.status = 'PENDING_CONFIRMATION'
            """)
    BigDecimal sumPendingBetween(
            @Param("householdId") UUID householdId,
            @Param("senderId") UUID senderId,
            @Param("receiverId") UUID receiverId
    );

    @Query("""
            SELECT COALESCE(SUM(s.amount), 0) FROM Settlement s
            WHERE s.household.id = :householdId
              AND s.sender.id = :senderId
              AND s.status = 'PENDING_CONFIRMATION'
            """)
    BigDecimal sumPendingSentBy(@Param("householdId") UUID householdId, @Param("senderId") UUID senderId);

    @Query("""
            SELECT COUNT(s) FROM Settlement s
            WHERE s.household.id = :householdId
              AND s.status = 'PENDING_CONFIRMATION'
              AND (s.sender.id = :userId OR s.receiver.id = :userId)
            """)
    long countPendingForUser(@Param("householdId") UUID householdId, @Param("userId") UUID userId);

    long countByHouseholdIdAndStatus(UUID householdId, SettlementStatus status);

    Optional<Settlement> findByHouseholdIdAndSenderIdAndIdempotencyKey(
            UUID householdId, UUID senderId, String idempotencyKey);
}
