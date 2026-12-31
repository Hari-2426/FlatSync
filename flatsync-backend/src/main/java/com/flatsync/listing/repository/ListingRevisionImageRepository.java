package com.flatsync.listing.repository;

import com.flatsync.listing.entity.ListingRevisionImage;
import com.flatsync.listing.entity.ListingRevisionImageId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface ListingRevisionImageRepository extends JpaRepository<ListingRevisionImage, ListingRevisionImageId> {

    @Query("""
            SELECT ri FROM ListingRevisionImage ri
            JOIN FETCH ri.image
            WHERE ri.revisionId = :revisionId
            ORDER BY ri.displayOrder ASC
            """)
    List<ListingRevisionImage> findAllByRevisionIdWithImage(@Param("revisionId") UUID revisionId);

    @Query("""
            SELECT ri FROM ListingRevisionImage ri
            JOIN FETCH ri.image
            WHERE ri.revisionId IN :revisionIds
            ORDER BY ri.displayOrder ASC
            """)
    List<ListingRevisionImage> findAllByRevisionIdInWithImage(@Param("revisionIds") Collection<UUID> revisionIds);

    @Query("""
            SELECT ri FROM ListingRevisionImage ri
            JOIN FETCH ri.image
            WHERE ri.revisionId IN :revisionIds AND ri.cover = TRUE
            """)
    List<ListingRevisionImage> findCoverImagesByRevisionIds(@Param("revisionIds") Collection<UUID> revisionIds);

    long countByRevisionId(UUID revisionId);

    long countByImageId(UUID imageId);
}
