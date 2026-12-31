package com.flatsync.flatmate.repository;

import com.flatsync.flatmate.entity.FlatmateDiscoveryProfile;
import com.flatsync.flatmate.enums.DiscoveryVisibility;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface FlatmateDiscoveryProfileRepository
        extends JpaRepository<FlatmateDiscoveryProfile, UUID>, JpaSpecificationExecutor<FlatmateDiscoveryProfile> {

    @Query("SELECT f FROM FlatmateDiscoveryProfile f JOIN FETCH f.user WHERE f.user.id = :userId")
    Optional<FlatmateDiscoveryProfile> findByUserIdWithUser(@Param("userId") UUID userId);

    Optional<FlatmateDiscoveryProfile> findByUserId(UUID userId);

    @Query("SELECT f FROM FlatmateDiscoveryProfile f JOIN FETCH f.user WHERE f.id = :id")
    Optional<FlatmateDiscoveryProfile> findByIdWithUser(@Param("id") UUID id);

    @Query("SELECT f FROM FlatmateDiscoveryProfile f JOIN FETCH f.user WHERE f.user.id IN :userIds")
    List<FlatmateDiscoveryProfile> findAllByUserIdInWithUser(@Param("userIds") List<UUID> userIds);

    @Query("""
            SELECT f FROM FlatmateDiscoveryProfile f
            JOIN FETCH f.user u
            WHERE f.visibility = :visibility
              AND u.accountStatus = com.flatsync.user.enums.AccountStatus.ACTIVE
              AND u.emailVerified = TRUE
              AND u.id <> :viewerId
            """)
    List<FlatmateDiscoveryProfile> findAllEligibleVisibleExcluding(
            @Param("visibility") DiscoveryVisibility visibility,
            @Param("viewerId") UUID viewerId
    );
}
