package com.flatsync.household.repository;

import com.flatsync.household.entity.HouseholdMember;
import com.flatsync.household.enums.HouseholdRole;
import com.flatsync.household.enums.MembershipStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface HouseholdMemberRepository extends JpaRepository<HouseholdMember, UUID> {

    @Query("""
            SELECT hm FROM HouseholdMember hm
            JOIN FETCH hm.household h
            LEFT JOIN FETCH h.linkedListing
            WHERE hm.user.id = :userId
              AND hm.membershipStatus = 'ACTIVE'
              AND h.status = 'ACTIVE'
            """)
    Optional<HouseholdMember> findActiveByUserId(@Param("userId") UUID userId);

    @Query("""
            SELECT hm FROM HouseholdMember hm
            JOIN FETCH hm.user
            WHERE hm.household.id = :householdId
              AND hm.membershipStatus = 'ACTIVE'
            ORDER BY CASE WHEN hm.role = 'ADMIN' THEN 0 ELSE 1 END, hm.joinedAt ASC
            """)
    List<HouseholdMember> findActiveByHouseholdIdWithUser(@Param("householdId") UUID householdId);

    Optional<HouseholdMember> findByHouseholdIdAndUserIdAndMembershipStatus(
            UUID householdId, UUID userId, MembershipStatus status
    );

    Optional<HouseholdMember> findByHouseholdIdAndRoleAndMembershipStatus(
            UUID householdId, HouseholdRole role, MembershipStatus status
    );

    long countByHouseholdIdAndMembershipStatus(UUID householdId, MembershipStatus status);

    boolean existsByUserIdAndMembershipStatus(UUID userId, MembershipStatus status);

    @Query("""
            SELECT hm FROM HouseholdMember hm
            JOIN FETCH hm.household h
            WHERE hm.user.id = :userId
              AND hm.membershipStatus <> 'ACTIVE'
            ORDER BY hm.leftAt DESC NULLS LAST, hm.updatedAt DESC
            """)
    List<HouseholdMember> findFormerMembershipsByUserId(@Param("userId") UUID userId);
}
