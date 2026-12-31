package com.flatsync.listing.repository;

import com.flatsync.listing.entity.FlatListingRevision;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ListingRevisionRepository extends JpaRepository<FlatListingRevision, UUID> {

    @Query("""
            SELECT DISTINCT r FROM FlatListingRevision r
            LEFT JOIN FETCH r.location
            LEFT JOIN FETCH r.pricing
            LEFT JOIN FETCH r.preference
            LEFT JOIN FETCH r.amenities
            WHERE r.id = :revisionId
            """)
    Optional<FlatListingRevision> findFullById(@Param("revisionId") UUID revisionId);

    @Query("""
            SELECT DISTINCT r FROM FlatListingRevision r
            LEFT JOIN FETCH r.location
            LEFT JOIN FETCH r.pricing
            WHERE r.id IN :ids
            """)
    List<FlatListingRevision> findSummariesByIds(@Param("ids") Collection<UUID> ids);

    @Query("SELECT COALESCE(MAX(r.revisionNumber), 0) FROM FlatListingRevision r WHERE r.listing.id = :listingId")
    Integer findMaxRevisionNumber(@Param("listingId") UUID listingId);
}
