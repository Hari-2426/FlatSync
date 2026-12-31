package com.flatsync.discovery.responsedtos;

import com.flatsync.listing.enums.BhkConfiguration;
import com.flatsync.listing.enums.ListingType;
import com.flatsync.listing.enums.PropertyType;
import com.flatsync.listing.responsedtos.ListingAmenityResponseDTO;
import com.flatsync.listing.responsedtos.ListingPreferencesResponseDTO;
import com.flatsync.preference.enums.FurnishingPreference;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PropertyDetailsResponseDTO {
    private UUID listingId;
    private String listingTitle;
    private String description;
    private ListingType listingType;
    private PropertyType propertyType;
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

    // Public-safe location ONLY (street address, society name, PIN excluded)
    private String locality;
    private String city;
    private String state;
    private String country;

    private PropertyPricingResponseDTO pricing;
    private List<ListingAmenityResponseDTO> amenities;
    private ListingPreferencesResponseDTO preferences;
    private List<PropertyImageResponseDTO> images;
    private PropertyOwnerResponseDTO listedBy;

    private boolean saved;
    private boolean ownedByCurrentUser;
    private boolean messagingAvailable;
    private Instant publishedAt;
}
