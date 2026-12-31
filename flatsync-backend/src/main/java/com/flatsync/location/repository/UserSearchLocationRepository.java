package com.flatsync.location.repository;

import com.flatsync.location.entity.UserSearchLocation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface UserSearchLocationRepository extends JpaRepository<UserSearchLocation, UUID> {

    Optional<UserSearchLocation> findByUserIdAndCurrentSelectionTrue(UUID userId);

    @Query("""
            SELECT u FROM UserSearchLocation u
            WHERE u.user.id = :userId
              AND u.locationMode = 'CITY'
              AND u.cityName IS NOT NULL
            ORDER BY u.selectedAt DESC
            """)
    List<UserSearchLocation> findRecentByUserId(@Param("userId") UUID userId);

    @Modifying
    @Query("UPDATE UserSearchLocation u SET u.currentSelection = FALSE WHERE u.user.id = :userId AND u.currentSelection = TRUE")
    void clearCurrentSelection(@Param("userId") UUID userId);

    @Modifying
    @Query("DELETE FROM UserSearchLocation u WHERE u.user.id = :userId AND u.locationMode = 'CITY' AND u.id = :id")
    int deleteRecentByIdAndUserId(@Param("id") UUID id, @Param("userId") UUID userId);

    @Modifying
    @Query("DELETE FROM UserSearchLocation u WHERE u.user.id = :userId AND u.locationMode = 'CITY' AND u.currentSelection = FALSE")
    void clearNonCurrentRecentByUserId(@Param("userId") UUID userId);

    @Modifying
    @Query("""
            DELETE FROM UserSearchLocation u
            WHERE u.user.id = :userId
              AND u.locationMode = com.flatsync.location.enums.LocationMode.CITY
              AND LOWER(u.cityName) = LOWER(:city)
              AND u.localityName IS NULL
              AND u.currentSelection = FALSE
            """)
    void deleteDuplicateRecentNoLocality(
            @Param("userId") UUID userId,
            @Param("city") String city
    );

    @Modifying
    @Query("""
            DELETE FROM UserSearchLocation u
            WHERE u.user.id = :userId
              AND u.locationMode = com.flatsync.location.enums.LocationMode.CITY
              AND LOWER(u.cityName) = LOWER(:city)
              AND LOWER(u.localityName) = LOWER(:locality)
              AND u.currentSelection = FALSE
            """)
    void deleteDuplicateRecentWithLocality(
            @Param("userId") UUID userId,
            @Param("city") String city,
            @Param("locality") String locality
    );
}
