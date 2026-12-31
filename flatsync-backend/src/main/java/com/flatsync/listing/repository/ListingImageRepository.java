package com.flatsync.listing.repository;

import com.flatsync.listing.entity.ListingImage;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface ListingImageRepository extends JpaRepository<ListingImage, UUID> {
    Optional<ListingImage> findByIdAndListingId(UUID id, UUID listingId);
}
