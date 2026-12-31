package com.flatsync.listing.requestdtos;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.List;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UpdateListingAmenitiesRequestDTO {

    private Long version;

    @NotNull(message = "Amenity codes list is required.")
    private List<String> amenityCodes;
}
