package com.flatsync.savedlisting.service;

import com.flatsync.discovery.responsedtos.PropertySearchResponseDTO;
import com.flatsync.listing.enums.ListingType;
import com.flatsync.savedlisting.responsedtos.SavedListingActionResponseDTO;
import com.flatsync.savedlisting.responsedtos.SavedListingCountResponseDTO;

import java.util.List;
import java.util.UUID;

public interface SavedListingService {

    SavedListingActionResponseDTO saveListing(UUID userId, UUID listingId);

    SavedListingActionResponseDTO unsaveListing(UUID userId, UUID listingId);

    PropertySearchResponseDTO getSavedListings(
            UUID userId,
            String search,
            ListingType listingType,
            String sort,
            int page,
            int size
    );

    SavedListingCountResponseDTO getSavedCount(UUID userId);

    List<UUID> getSavedIds(UUID userId);
}
