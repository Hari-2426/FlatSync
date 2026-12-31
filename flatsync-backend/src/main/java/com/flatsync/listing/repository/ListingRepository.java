package com.flatsync.listing.repository;

import com.flatsync.listing.entity.FlatListing;
import com.flatsync.listing.enums.ListingStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ListingRepository extends JpaRepository<FlatListing, UUID> {

    @Query("SELECT l FROM FlatListing l JOIN FETCH l.owner WHERE l.id = :id")
    Optional<FlatListing> findByIdWithOwner(@Param("id") UUID id);

    List<FlatListing> findAllByOwnerIdAndStatusNot(UUID ownerId, ListingStatus excluded);

    @Query(
            value = """
                    SELECT l FROM FlatListing l
                    LEFT JOIN FlatListingRevision r ON r.id = COALESCE(l.draftRevisionId, l.publishedRevisionId)
                    LEFT JOIN ListingLocation loc ON loc.revision.id = r.id
                    WHERE l.owner.id = :ownerId
                      AND l.status <> 'REMOVED'
                      AND (:statusName = '' OR CAST(l.status AS string) = :statusName)
                      AND (:searchPattern = ''
                           OR LOWER(COALESCE(r.listingTitle, '')) LIKE :searchPattern
                           OR LOWER(COALESCE(loc.locality, '')) LIKE :searchPattern
                           OR LOWER(COALESCE(loc.city, '')) LIKE :searchPattern)
                    """,
            countQuery = """
                    SELECT COUNT(l) FROM FlatListing l
                    LEFT JOIN FlatListingRevision r ON r.id = COALESCE(l.draftRevisionId, l.publishedRevisionId)
                    LEFT JOIN ListingLocation loc ON loc.revision.id = r.id
                    WHERE l.owner.id = :ownerId
                      AND l.status <> 'REMOVED'
                      AND (:statusName = '' OR CAST(l.status AS string) = :statusName)
                      AND (:searchPattern = ''
                           OR LOWER(COALESCE(r.listingTitle, '')) LIKE :searchPattern
                           OR LOWER(COALESCE(loc.locality, '')) LIKE :searchPattern
                           OR LOWER(COALESCE(loc.city, '')) LIKE :searchPattern)
                    """
    )
    Page<FlatListing> searchOwnerListings(
            @Param("ownerId") UUID ownerId,
            @Param("statusName") String statusName,
            @Param("searchPattern") String searchPattern,
            Pageable pageable
    );

    @Query("""
            SELECT l.status, COUNT(l) FROM FlatListing l
            WHERE l.owner.id = :ownerId AND l.status <> 'REMOVED'
            GROUP BY l.status
            """)
    List<Object[]> countByOwnerGroupedByStatus(@Param("ownerId") UUID ownerId);
}
