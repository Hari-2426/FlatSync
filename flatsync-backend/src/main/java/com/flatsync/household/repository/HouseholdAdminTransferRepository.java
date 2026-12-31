package com.flatsync.household.repository;

import com.flatsync.household.entity.HouseholdAdminTransfer;
import com.flatsync.household.enums.AdminTransferStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface HouseholdAdminTransferRepository extends JpaRepository<HouseholdAdminTransfer, UUID> {

    @Query("""
            SELECT t FROM HouseholdAdminTransfer t
            JOIN FETCH t.fromAdmin
            JOIN FETCH t.toMember
            JOIN FETCH t.household
            WHERE t.household.id = :householdId
              AND t.status = 'PENDING'
            """)
    Optional<HouseholdAdminTransfer> findPendingByHouseholdId(@Param("householdId") UUID householdId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT t FROM HouseholdAdminTransfer t WHERE t.id = :id")
    Optional<HouseholdAdminTransfer> findByIdForUpdate(@Param("id") UUID id);

    @Query("""
            SELECT t FROM HouseholdAdminTransfer t
            JOIN FETCH t.fromAdmin
            JOIN FETCH t.household
            WHERE t.toMember.id = :userId
              AND t.status = :status
            """)
    Optional<HouseholdAdminTransfer> findFirstByToMemberIdAndStatus(
            @Param("userId") UUID userId,
            @Param("status") AdminTransferStatus status
    );
}
