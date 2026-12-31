package com.flatsync.listing.responsedtos;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * Public-safe location DTO. Never exposes street addresses, society name,
 * PIN code, identifying landmark, or exact coordinates.
 */
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PublicListingLocationResponseDTO {
    private String country;
    private String state;
    private String city;
    private String locality;
}
