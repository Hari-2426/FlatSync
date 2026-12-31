package com.flatsync.recentlyviewed.repository;

import com.flatsync.recentlyviewed.entity.RecentlyViewedListing;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.UUID;

public interface RecentlyViewedListingRepository extends JpaRepository<RecentlyViewedListing, UUID> {

    /**
     * Concurrency-safe PostgreSQL upsert — eliminates HTTP 409/duplicates under StrictMode or rapid refreshes.
     */
    @Modifying
    @Query(value = """
            INSERT INTO recently_viewed_listings (id, user_id, listing_id, first_viewed_at, last_viewed_at)
            VALUES (:id, :userId, :listingId, NOW(), NOW())
            ON CONFLICT (user_id, listing_id)
            DO UPDATE SET last_viewed_at = NOW()
            """, nativeQuery = true)
    void upsertView(
            @Param("id") UUID id,
            @Param("userId") UUID userId,
            @Param("listingId") UUID listingId
    );

    @Modifying
    @Query(value = """
            DELETE FROM recently_viewed_listings
            WHERE user_id = :userId
              AND id NOT IN (
                  SELECT id FROM recently_viewed_listings
                  WHERE user_id = :userId
                  ORDER BY last_viewed_at DESC
                  LIMIT :maxItems
              )
            """, nativeQuery = true)
    void pruneOverflow(@Param("userId") UUID userId, @Param("maxItems") int maxItems);

    @Query(
            value = """
                    SELECT rv FROM RecentlyViewedListing rv
                    JOIN FETCH rv.listing l
                    JOIN l.owner o
                    WHERE rv.user.id = :userId
                      AND l.status = com.flatsync.listing.enums.ListingStatus.ACTIVE
                      AND l.publishedRevisionId IS NOT NULL
                      AND o.accountStatus = com.flatsync.user.enums.AccountStatus.ACTIVE
                    ORDER BY rv.lastViewedAt DESC
                    """,
            countQuery = """
                    SELECT COUNT(rv) FROM RecentlyViewedListing rv
                    JOIN rv.listing l
                    JOIN l.owner o
                    WHERE rv.user.id = :userId
                      AND l.status = com.flatsync.listing.enums.ListingStatus.ACTIVE
                      AND l.publishedRevisionId IS NOT NULL
                      AND o.accountStatus = com.flatsync.user.enums.AccountStatus.ACTIVE
                    """
    )
    Page<RecentlyViewedListing> findActiveByUserIdOrderByLastViewedAtDesc(
            @Param("userId") UUID userId,
            Pageable pageable
    );

    @Query("""
            SELECT COUNT(rv) FROM RecentlyViewedListing rv
            JOIN rv.listing l
            JOIN l.owner o
            WHERE rv.user.id = :userId
              AND l.status = com.flatsync.listing.enums.ListingStatus.ACTIVE
              AND l.publishedRevisionId IS NOT NULL
              AND o.accountStatus = com.flatsync.user.enums.AccountStatus.ACTIVE
            """)
    long countActiveByUserId(@Param("userId") UUID userId);

    @Modifying
    @Query("DELETE FROM RecentlyViewedListing rv WHERE rv.user.id = :userId AND rv.listing.id = :listingId")
    int deleteByUserIdAndListingId(@Param("userId") UUID userId, @Param("listingId") UUID listingId);

    @Modifying
    @Query("DELETE FROM RecentlyViewedListing rv WHERE rv.user.id = :userId")
    void deleteAllByUserId(@Param("userId") UUID userId);
}
