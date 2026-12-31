package com.flatsync.groupcompatibility.service;

import com.flatsync.groupcompatibility.responsedtos.GroupCompatibilityResponseDTO;

import java.util.UUID;

public interface GroupCompatibilityService {

    /**
     * Computes privacy-safe group compatibility for a candidate against active members of a household.
     * Excludes candidate themselves, inactive/former/removed members, and blocked users.
     */
    GroupCompatibilityResponseDTO computeForCandidate(UUID householdId, UUID candidateUserId);

    /**
     * Computes group compatibility for an active property listing explicitly linked to an active household.
     * Returns null when no active shared-living household is linked to the listing.
     */
    GroupCompatibilityResponseDTO computeForLinkedListing(UUID listingId, UUID viewerUserId);

    /**
     * For a household admin with an available vacancy: returns BOTH personal and household compatibility
     * for an eligible visible flatmate discovery profile.
     */
    GroupCompatibilityResponseDTO computeForFlatmateProfile(UUID adminUserId, UUID targetProfileId);
}
