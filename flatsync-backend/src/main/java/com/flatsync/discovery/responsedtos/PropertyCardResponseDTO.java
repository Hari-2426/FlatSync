package com.flatsync.discovery.responsedtos;

import com.flatsync.listing.enums.BhkConfiguration;
import com.flatsync.listing.enums.ListingType;
import com.flatsync.listing.enums.PricingBasis;
import com.flatsync.listing.enums.PropertyType;
import com.flatsync.preference.enums.FurnishingPreference;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PropertyCardResponseDTO {
    private UUID listingId;
    private String listingTitle;
    private ListingType listingType;
    private PropertyType propertyType;
    private BhkConfiguration bhkConfiguration;
    private FurnishingPreference furnishingStatus;
    private Integer vacancies;
    private boolean availableImmediately;
    private LocalDate availableFrom;
    private String locality;
    private String city;
    private String state;
    private BigDecimal monthlyRent;
    private PricingBasis pricingBasis;
    private boolean negotiable;
    private boolean brokerageFree;
    private String coverImageUrl;
    private List<PropertyImageResponseDTO> images;
    private boolean saved;
    private boolean ownedByCurrentUser;
    private Instant publishedAt;
}
