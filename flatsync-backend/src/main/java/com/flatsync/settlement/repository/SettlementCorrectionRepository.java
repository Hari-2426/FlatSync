package com.flatsync.settlement.repository;

import com.flatsync.settlement.entity.SettlementCorrection;
import com.flatsync.settlement.enums.SettlementCorrectionStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface SettlementCorrectionRepository extends JpaRepository<SettlementCorrection, UUID> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT c FROM SettlementCorrection c WHERE c.id = :id")
    Optional<SettlementCorrection> findByIdForUpdate(@Param("id") UUID id);

    @Query("""
            SELECT c FROM SettlementCorrection c
            JOIN FETCH c.settlement s
            JOIN FETCH s.sender
            JOIN FETCH s.receiver
            JOIN FETCH c.requestedBy
            WHERE s.household.id = :householdId
              AND c.status = :status
            """)
    List<SettlementCorrection> findByHouseholdAndStatus(
            @Param("householdId") UUID householdId,
            @Param("status") SettlementCorrectionStatus status
    );

    Optional<SettlementCorrection> findBySettlementIdAndStatus(UUID settlementId, SettlementCorrectionStatus status);

    @Query("""
            SELECT COUNT(c) FROM SettlementCorrection c
            JOIN c.settlement s
            WHERE s.household.id = :householdId
              AND c.status = 'PENDING'
              AND (s.sender.id = :userId OR s.receiver.id = :userId)
            """)
    long countPendingForUser(@Param("householdId") UUID householdId, @Param("userId") UUID userId);
}
