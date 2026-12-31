package com.flatsync.listing.requestdtos;

import com.flatsync.listing.enums.ListingStep;
import com.flatsync.listing.enums.ListingType;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateListingDraftRequestDTO {

    @Size(max = 120, message = "Listing title must be 120 characters or fewer.")
    private String listingTitle;

    private ListingType listingType;

    @Size(max = 100, message = "City must be 100 characters or fewer.")
    private String city;

    private ListingStep lastVisitedStep;
}
