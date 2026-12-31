package com.flatsync.household.repository;

import com.flatsync.household.entity.HouseholdActivity;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface HouseholdActivityRepository extends JpaRepository<HouseholdActivity, UUID> {

    @Query("""
            SELECT a FROM HouseholdActivity a
            LEFT JOIN FETCH a.actor
            WHERE a.household.id = :householdId
              AND (
                CAST(:cursorTime AS timestamp) IS NULL
                OR a.createdAt < :cursorTime
                OR (a.createdAt = :cursorTime AND a.id < :cursorId)
              )
            ORDER BY a.createdAt DESC, a.id DESC
            """)
    List<HouseholdActivity> findFeed(
            @Param("householdId") UUID householdId,
            @Param("cursorTime") Instant cursorTime,
            @Param("cursorId") UUID cursorId,
            Pageable pageable
    );
}
