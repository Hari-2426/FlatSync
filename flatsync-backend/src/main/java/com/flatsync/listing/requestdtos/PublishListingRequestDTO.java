package com.flatsync.listing.requestdtos;

import jakarta.validation.constraints.AssertTrue;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PublishListingRequestDTO {

    private Long version;

    @AssertTrue(message = "Please confirm that the listing information is accurate and you have permission to list this property.")
    private boolean termsConfirmed;
}
