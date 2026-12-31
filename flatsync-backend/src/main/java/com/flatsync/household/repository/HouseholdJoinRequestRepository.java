package com.flatsync.household.repository;

import com.flatsync.household.entity.HouseholdJoinRequest;
import com.flatsync.household.enums.JoinRequestStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface HouseholdJoinRequestRepository extends JpaRepository<HouseholdJoinRequest, UUID> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT r FROM HouseholdJoinRequest r JOIN FETCH r.applicant WHERE r.id = :id")
    Optional<HouseholdJoinRequest> findByIdForUpdate(@Param("id") UUID id);

    @Query("""
            SELECT r FROM HouseholdJoinRequest r
            JOIN FETCH r.applicant
            WHERE r.household.id = :householdId
              AND r.status = 'PENDING'
            ORDER BY r.createdAt ASC
            """)
    List<HouseholdJoinRequest> findPendingByHouseholdId(@Param("householdId") UUID householdId);

    @Query("""
            SELECT r FROM HouseholdJoinRequest r
            JOIN FETCH r.household h
            WHERE r.applicant.id = :applicantId
              AND r.status = 'PENDING'
            ORDER BY r.createdAt DESC
            """)
    List<HouseholdJoinRequest> findPendingByApplicantId(@Param("applicantId") UUID applicantId);

    boolean existsByHouseholdIdAndApplicantIdAndStatus(UUID householdId, UUID applicantId, JoinRequestStatus status);

    long countByHouseholdIdAndStatus(UUID householdId, JoinRequestStatus status);

    @Modifying
    @Query("""
            UPDATE HouseholdJoinRequest r
            SET r.status = 'CANCELLED', r.updatedAt = :now
            WHERE r.applicant.id = :applicantId
              AND r.status = 'PENDING'
              AND r.id <> :exceptId
            """)
    int cancelOtherPendingForApplicant(
            @Param("applicantId") UUID applicantId,
            @Param("exceptId") UUID exceptId,
            @Param("now") Instant now
    );
}
