package com.flatsync.listing.responsedtos;

import com.flatsync.listing.enums.ListingStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ListingPublicationResponseDTO {
    private UUID listingId;
    private UUID publishedRevisionId;
    private ListingStatus status;
    private Instant publishedAt;
    private Instant expiresAt;
    private boolean updatedExistingListing;
}
