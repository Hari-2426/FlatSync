package com.flatsync.listing.requestdtos;

import com.flatsync.listing.enums.ListingStep;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UpdateListingProgressRequestDTO {

    private Long version;

    @NotNull(message = "Step is required.")
    private ListingStep lastVisitedStep;
}
