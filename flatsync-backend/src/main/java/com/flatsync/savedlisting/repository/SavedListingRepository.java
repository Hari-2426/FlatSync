package com.flatsync.savedlisting.repository;

import com.flatsync.listing.enums.ListingStatus;
import com.flatsync.savedlisting.entity.SavedListing;
import com.flatsync.user.enums.AccountStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public interface SavedListingRepository extends JpaRepository<SavedListing, UUID> {

    boolean existsByUserIdAndListingId(UUID userId, UUID listingId);

    void deleteByUserIdAndListingId(UUID userId, UUID listingId);

    @Query("""
            SELECT s.listing.id FROM SavedListing s
            WHERE s.user.id = :userId
              AND s.listing.id IN :listingIds
            """)
    Set<UUID> findSavedListingIdsIn(@Param("userId") UUID userId, @Param("listingIds") Collection<UUID> listingIds);

    @Query("""
            SELECT s.listing.id FROM SavedListing s
            JOIN s.listing l
            JOIN l.owner o
            WHERE s.user.id = :userId
              AND l.status = :status
              AND l.publishedRevisionId IS NOT NULL
              AND o.accountStatus = :ownerStatus
            """)
    List<UUID> findActiveSavedListingIds(
            @Param("userId") UUID userId,
            @Param("status") ListingStatus status,
            @Param("ownerStatus") AccountStatus ownerStatus
    );

    @Query("""
            SELECT COUNT(s) FROM SavedListing s
            JOIN s.listing l
            JOIN l.owner o
            WHERE s.user.id = :userId
              AND l.status = :status
              AND l.publishedRevisionId IS NOT NULL
              AND o.accountStatus = :ownerStatus
            """)
    long countActiveSavedListings(
            @Param("userId") UUID userId,
            @Param("status") ListingStatus status,
            @Param("ownerStatus") AccountStatus ownerStatus
    );

    @Query(
            value = """
                    SELECT s FROM SavedListing s
                    JOIN FETCH s.listing l
                    JOIN FETCH l.owner o
                    WHERE s.user.id = :userId
                      AND l.status = 'ACTIVE'
                      AND l.publishedRevisionId IS NOT NULL
                      AND o.accountStatus = 'ACTIVE'
                    ORDER BY s.createdAt DESC, s.id DESC
                    """,
            countQuery = """
                    SELECT COUNT(s) FROM SavedListing s
                    JOIN s.listing l
                    JOIN l.owner o
                    WHERE s.user.id = :userId
                      AND l.status = 'ACTIVE'
                      AND l.publishedRevisionId IS NOT NULL
                      AND o.accountStatus = 'ACTIVE'
                    """
    )
    Page<SavedListing> findActiveSavedByUser(@Param("userId") UUID userId, Pageable pageable);
}
