package com.flatsync.location.responsedtos;

import com.flatsync.location.enums.LocationType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LocationSuggestionResponseDTO {
    private LocationType type; // CITY | LOCALITY | PROPERTY
    private String label;
    private String subtitle;
    private String city;
    private String state;
    private String locality;
    private UUID listingId;
    private UUID cityId;
}
