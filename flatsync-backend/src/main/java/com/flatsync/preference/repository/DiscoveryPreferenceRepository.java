package com.flatsync.preference.repository;

import com.flatsync.preference.entity.DiscoveryPreference;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface DiscoveryPreferenceRepository extends JpaRepository<DiscoveryPreference, UUID> {

    @Query("""
            SELECT dp FROM DiscoveryPreference dp
            LEFT JOIN FETCH dp.preferredLocalities
            WHERE dp.user.id = :userId
            """)
    Optional<DiscoveryPreference> findByUserIdWithLocalities(@Param("userId") UUID userId);

    @Query("""
            SELECT DISTINCT dp FROM DiscoveryPreference dp
            LEFT JOIN FETCH dp.preferredLocalities
            WHERE dp.user.id IN :userIds
            """)
    List<DiscoveryPreference> findAllByUserIdInWithLocalities(@Param("userIds") List<UUID> userIds);
}
