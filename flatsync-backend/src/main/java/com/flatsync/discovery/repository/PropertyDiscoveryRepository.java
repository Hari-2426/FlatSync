package com.flatsync.discovery.repository;

import com.flatsync.listing.entity.FlatListing;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface PropertyDiscoveryRepository extends JpaRepository<FlatListing, UUID>, JpaSpecificationExecutor<FlatListing> {

    @Query("""
            SELECT DISTINCT loc.city
            FROM FlatListing l
            JOIN FlatListingRevision r ON r.id = l.publishedRevisionId
            JOIN ListingLocation loc ON loc.revision.id = r.id
            JOIN l.owner o
            WHERE l.status = 'ACTIVE'
              AND l.publishedRevisionId IS NOT NULL
              AND o.accountStatus = 'ACTIVE'
              AND loc.city IS NOT NULL
              AND TRIM(loc.city) <> ''
            ORDER BY loc.city ASC
            """)
    List<String> findDistinctActiveCities();

    @Query("""
            SELECT DISTINCT loc.city, loc.locality
            FROM FlatListing l
            JOIN FlatListingRevision r ON r.id = l.publishedRevisionId
            JOIN ListingLocation loc ON loc.revision.id = r.id
            JOIN l.owner o
            WHERE l.status = 'ACTIVE'
              AND l.publishedRevisionId IS NOT NULL
              AND o.accountStatus = 'ACTIVE'
              AND loc.city IS NOT NULL
              AND loc.locality IS NOT NULL
              AND (LOWER(loc.city) LIKE :pattern OR LOWER(loc.locality) LIKE :pattern)
            ORDER BY loc.city ASC, loc.locality ASC
            """)
    List<Object[]> findMatchingActiveLocations(@Param("pattern") String pattern);

    @Query("""
            SELECT l.id, r.listingTitle, loc.locality, loc.city
            FROM FlatListing l
            JOIN FlatListingRevision r ON r.id = l.publishedRevisionId
            JOIN ListingLocation loc ON loc.revision.id = r.id
            JOIN l.owner o
            WHERE l.status = 'ACTIVE'
              AND l.publishedRevisionId IS NOT NULL
              AND o.accountStatus = 'ACTIVE'
              AND r.listingTitle IS NOT NULL
              AND (LOWER(r.listingTitle) LIKE :pattern
                   OR LOWER(COALESCE(loc.locality, '')) LIKE :pattern
                   OR LOWER(COALESCE(loc.city, '')) LIKE :pattern)
            ORDER BY l.publishedAt DESC
            """)
    List<Object[]> findMatchingActiveTitles(@Param("pattern") String pattern);
}
