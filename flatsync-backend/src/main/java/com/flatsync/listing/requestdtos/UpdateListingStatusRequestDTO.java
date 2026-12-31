package com.flatsync.listing.requestdtos;

import com.flatsync.listing.enums.ListingStatus;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UpdateListingStatusRequestDTO {

    @NotNull(message = "Target listing status is required.")
    private ListingStatus status;
}
