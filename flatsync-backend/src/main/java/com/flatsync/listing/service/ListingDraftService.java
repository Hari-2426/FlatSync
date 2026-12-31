package com.flatsync.listing.service;

import com.flatsync.listing.entity.FlatListing;
import com.flatsync.listing.entity.FlatListingRevision;
import com.flatsync.listing.requestdtos.CreateListingDraftRequestDTO;
import com.flatsync.listing.requestdtos.UpdateListingAmenitiesRequestDTO;
import com.flatsync.listing.requestdtos.UpdateListingLocationRequestDTO;
import com.flatsync.listing.requestdtos.UpdateListingPreferencesRequestDTO;
import com.flatsync.listing.requestdtos.UpdateListingProgressRequestDTO;
import com.flatsync.listing.requestdtos.UpdateListingPricingRequestDTO;
import com.flatsync.listing.requestdtos.UpdatePropertyDetailsRequestDTO;
import com.flatsync.listing.responsedtos.ListingCompletionResponseDTO;
import com.flatsync.listing.responsedtos.ListingDraftResponseDTO;

import java.util.UUID;

public interface ListingDraftService {

    ListingDraftResponseDTO createDraft(UUID ownerId, CreateListingDraftRequestDTO request);

    ListingDraftResponseDTO getDraft(UUID ownerId, UUID listingId);

    ListingDraftResponseDTO updatePropertyDetails(UUID ownerId, UUID listingId, UpdatePropertyDetailsRequestDTO request);

    ListingDraftResponseDTO updateLocation(UUID ownerId, UUID listingId, UpdateListingLocationRequestDTO request);

    ListingDraftResponseDTO updatePricing(UUID ownerId, UUID listingId, UpdateListingPricingRequestDTO request);

    ListingDraftResponseDTO updateAmenities(UUID ownerId, UUID listingId, UpdateListingAmenitiesRequestDTO request);

    ListingDraftResponseDTO updatePreferences(UUID ownerId, UUID listingId, UpdateListingPreferencesRequestDTO request);

    ListingDraftResponseDTO updateProgress(UUID ownerId, UUID listingId, UpdateListingProgressRequestDTO request);

    ListingCompletionResponseDTO getCompletion(UUID ownerId, UUID listingId);

    ListingDraftResponseDTO startEditRevision(UUID ownerId, UUID listingId);

    void discardPendingDraft(UUID ownerId, UUID listingId);

    FlatListing getOwnedListingOrThrow(UUID ownerId, UUID listingId);

    FlatListingRevision getOrCreateEditableRevision(FlatListing listing);
}
