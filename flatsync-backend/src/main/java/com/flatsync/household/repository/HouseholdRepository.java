package com.flatsync.household.repository;

import com.flatsync.household.entity.Household;
import com.flatsync.household.enums.HouseholdStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface HouseholdRepository extends JpaRepository<Household, UUID> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT h FROM Household h WHERE h.id = :id")
    Optional<Household> findByIdForUpdate(@Param("id") UUID id);

    @Query("SELECT h FROM Household h LEFT JOIN FETCH h.linkedListing WHERE h.id = :id")
    Optional<Household> findByIdWithListing(@Param("id") UUID id);

    @Query("""
            SELECT h FROM Household h
            WHERE h.linkedListing.id = :listingId
              AND h.status = :status
            """)
    Optional<Household> findByLinkedListingIdAndStatus(
            @Param("listingId") UUID listingId,
            @Param("status") HouseholdStatus status
    );

    boolean existsByLinkedListingIdAndStatus(UUID listingId, HouseholdStatus status);
}
