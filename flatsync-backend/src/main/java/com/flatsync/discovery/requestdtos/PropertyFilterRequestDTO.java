package com.flatsync.discovery.requestdtos;

import com.flatsync.discovery.enums.PropertySortType;
import com.flatsync.listing.enums.BhkConfiguration;
import com.flatsync.listing.enums.ListingType;
import com.flatsync.listing.enums.PropertyType;
import com.flatsync.preference.enums.FurnishingPreference;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PropertyFilterRequestDTO {
    private String search;
    private String city;
    private List<String> localities;
    private BigDecimal minimumRent;
    private BigDecimal maximumRent;
    private BigDecimal maximumDeposit;
    private ListingType listingType;
    private List<PropertyType> propertyTypes;
    private List<BhkConfiguration> configurations;
    private List<FurnishingPreference> furnishingTypes;
    private Boolean availableNow;
    private LocalDate availableBy;
    private List<String> amenities;
    private String smokingPolicy;
    private String drinkingPolicy;
    private String foodPreference;
    private String petPolicy;
    private String guestPolicy;
    private String cleanlinessPreference;
    private String sleepSchedule;
    private Boolean brokerageFree;
    private Boolean negotiable;
    private PropertySortType sort;
    private UUID excludeOwnerId;
    private Integer page;
    private Integer size;
}
