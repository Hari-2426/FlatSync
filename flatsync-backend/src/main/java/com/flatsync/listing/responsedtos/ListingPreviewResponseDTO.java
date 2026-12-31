package com.flatsync.listing.responsedtos;

import com.flatsync.listing.enums.BhkConfiguration;
import com.flatsync.listing.enums.ListingStatus;
import com.flatsync.listing.enums.ListingType;
import com.flatsync.listing.enums.PricingBasis;
import com.flatsync.listing.enums.PropertyType;
import com.flatsync.preference.enums.FurnishingPreference;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * Safe listing preview representation — excludes exact residential address,
 * email, phone number, and DOB.
 */
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ListingPreviewResponseDTO {
    private UUID listingId;
    private ListingStatus status;
    private boolean isDraftPreview;
    private Long revisionVersion;
    private ListingType listingType;
    private PropertyType propertyType;
    private String listingTitle;
    private BhkConfiguration bhkConfiguration;
    private Integer bedrooms;
    private Integer bathrooms;
    private Integer balconies;
    private Integer builtUpArea;
    private Integer floorNumber;
    private Integer totalFloors;
    private Integer vacancies;
    private Integer existingOccupants;
    private FurnishingPreference furnishingStatus;
    private boolean availableImmediately;
    private LocalDate availableFrom;
    private String description;
    private PublicListingLocationResponseDTO location;
    private ListingPricingResponseDTO pricing;
    private List<ListingAmenityResponseDTO> amenities;
    private ListingPreferencesResponseDTO preferences;
    private List<ListingImageResponseDTO> images;
    private String publisherFirstName;
    private Integer publisherMemberSinceYear;
    private boolean termsConfirmed;
    private ListingCompletionResponseDTO completion;
    private Instant publishedAt;
    private Instant updatedAt;
    private PricingBasis pricingBasis;
}
