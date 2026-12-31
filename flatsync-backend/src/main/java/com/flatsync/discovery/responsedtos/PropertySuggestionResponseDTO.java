package com.flatsync.discovery.responsedtos;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PropertySuggestionResponseDTO {
    private String type; // CITY | LOCALITY | LISTING
    private String label;
    private String subtitle;
    private String city;
    private String locality;
    private UUID listingId;
}
