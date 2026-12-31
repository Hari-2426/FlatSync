package com.flatsync.household.repository;

import com.flatsync.household.entity.HouseholdInvitation;
import com.flatsync.household.enums.InvitationStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface HouseholdInvitationRepository extends JpaRepository<HouseholdInvitation, UUID> {

    @Query("""
            SELECT i FROM HouseholdInvitation i
            JOIN FETCH i.household h
            WHERE i.invitationTokenHash = :tokenHash
            """)
    Optional<HouseholdInvitation> findByTokenHashWithHousehold(@Param("tokenHash") String tokenHash);

    @Query("""
            SELECT i FROM HouseholdInvitation i
            JOIN FETCH i.household h
            WHERE i.invitationCodeHash = :codeHash
            """)
    Optional<HouseholdInvitation> findByCodeHashWithHousehold(@Param("codeHash") String codeHash);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT i FROM HouseholdInvitation i WHERE i.id = :id")
    Optional<HouseholdInvitation> findByIdForUpdate(@Param("id") UUID id);

    @Query("""
            SELECT i FROM HouseholdInvitation i
            LEFT JOIN FETCH i.invitedUser
            WHERE i.household.id = :householdId
            ORDER BY i.createdAt DESC
            """)
    List<HouseholdInvitation> findAllByHouseholdId(@Param("householdId") UUID householdId);

    @Query("""
            SELECT i FROM HouseholdInvitation i
            JOIN FETCH i.household h
            JOIN FETCH i.createdBy
            WHERE i.invitedUser.id = :userId
              AND i.status = 'ACTIVE'
            ORDER BY i.createdAt DESC
            """)
    List<HouseholdInvitation> findActiveForInvitedUser(@Param("userId") UUID userId);

    List<HouseholdInvitation> findByHouseholdIdAndStatus(UUID householdId, InvitationStatus status);
}
