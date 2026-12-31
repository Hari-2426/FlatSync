package com.flatsync.listing.responsedtos;

import com.flatsync.listing.enums.AmenityCategory;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ListingAmenityResponseDTO {
    private String code;
    private String displayName;
    private AmenityCategory category;
    private Integer displayOrder;
}
