package com.flatsync.listing.service;

import com.flatsync.listing.enums.ListingStatus;
import com.flatsync.listing.requestdtos.PublishListingRequestDTO;
import com.flatsync.listing.requestdtos.UpdateListingStatusRequestDTO;
import com.flatsync.listing.responsedtos.ListingAmenityResponseDTO;
import com.flatsync.listing.responsedtos.ListingPreviewResponseDTO;
import com.flatsync.listing.responsedtos.ListingPublicationResponseDTO;
import com.flatsync.listing.responsedtos.MyListingsPageResponseDTO;

import java.util.List;
import java.util.UUID;

public interface ListingService {

    MyListingsPageResponseDTO getMyListings(
            UUID ownerId,
            ListingStatus status,
            String search,
            String sortBy,
            int page,
            int size
    );

    ListingPreviewResponseDTO getOwnerPreview(UUID ownerId, UUID listingId, boolean preferDraft);

    ListingPublicationResponseDTO publishListing(UUID ownerId, UUID listingId, PublishListingRequestDTO request);

    ListingPreviewResponseDTO updateListingStatus(UUID ownerId, UUID listingId, UpdateListingStatusRequestDTO request);

    void removeListing(UUID ownerId, UUID listingId);

    List<ListingAmenityResponseDTO> getAmenitiesCatalog();
}
