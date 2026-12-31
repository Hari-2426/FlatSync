package com.flatsync.discovery.controller;

import com.flatsync.common.responsedtos.ApiResponseDTO;
import com.flatsync.discovery.constants.DiscoveryConstants;
import com.flatsync.discovery.enums.PropertySortType;
import com.flatsync.discovery.requestdtos.PropertyFilterRequestDTO;
import com.flatsync.discovery.responsedtos.PropertyCardResponseDTO;
import com.flatsync.discovery.responsedtos.PropertyDetailsResponseDTO;
import com.flatsync.discovery.responsedtos.PropertySearchResponseDTO;
import com.flatsync.discovery.responsedtos.PropertySuggestionResponseDTO;
import com.flatsync.discovery.service.PropertyDiscoveryService;
import com.flatsync.listing.enums.BhkConfiguration;
import com.flatsync.listing.enums.ListingType;
import com.flatsync.listing.enums.PropertyType;
import com.flatsync.preference.enums.FurnishingPreference;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping(DiscoveryConstants.DISCOVERY_BASE)
@RequiredArgsConstructor
@Tag(name = "Property Discovery", description = "Search, filter, inspect, and recommend published active flats")
@SecurityRequirement(name = "bearerAuth")
public class PropertyDiscoveryController {

    private final PropertyDiscoveryService discoveryService;

    @GetMapping("/flats")
    @Operation(summary = "Search and filter published active flats with server-side pagination")
    public ResponseEntity<ApiResponseDTO<PropertySearchResponseDTO>> searchFlats(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String city,
            @RequestParam(required = false) List<String> localities,
            @RequestParam(required = false) BigDecimal minimumRent,
            @RequestParam(required = false) BigDecimal maximumRent,
            @RequestParam(required = false) BigDecimal maximumDeposit,
            @RequestParam(required = false) ListingType listingType,
            @RequestParam(required = false) List<PropertyType> propertyTypes,
            @RequestParam(required = false) List<BhkConfiguration> configurations,
            @RequestParam(required = false) List<FurnishingPreference> furnishingTypes,
            @RequestParam(required = false) Boolean availableNow,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate availableBy,
            @RequestParam(required = false) List<String> amenities,
            @RequestParam(required = false) String smokingPolicy,
            @RequestParam(required = false) String drinkingPolicy,
            @RequestParam(required = false) String foodPreference,
            @RequestParam(required = false) String petPolicy,
            @RequestParam(required = false) String guestPolicy,
            @RequestParam(required = false) String cleanlinessPreference,
            @RequestParam(required = false) String sleepSchedule,
            @RequestParam(required = false) Boolean brokerageFree,
            @RequestParam(required = false) Boolean negotiable,
            @RequestParam(defaultValue = "RECOMMENDED") PropertySortType sort,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "12") int size
    ) {
        UUID viewerId = UUID.fromString(jwt.getSubject());
        PropertyFilterRequestDTO filter = PropertyFilterRequestDTO.builder()
                .search(search)
                .city(city)
                .localities(localities)
                .minimumRent(minimumRent)
                .maximumRent(maximumRent)
                .maximumDeposit(maximumDeposit)
                .listingType(listingType)
                .propertyTypes(propertyTypes)
                .configurations(configurations)
                .furnishingTypes(furnishingTypes)
                .availableNow(availableNow)
                .availableBy(availableBy)
                .amenities(amenities)
                .smokingPolicy(smokingPolicy)
                .drinkingPolicy(drinkingPolicy)
                .foodPreference(foodPreference)
                .petPolicy(petPolicy)
                .guestPolicy(guestPolicy)
                .cleanlinessPreference(cleanlinessPreference)
                .sleepSchedule(sleepSchedule)
                .brokerageFree(brokerageFree)
                .negotiable(negotiable)
                .sort(sort)
                .page(page)
                .size(size)
                .build();

        return ResponseEntity.ok(ApiResponseDTO.ok(
                "Flats fetched",
                discoveryService.searchFlats(viewerId, filter)
        ));
    }

    @GetMapping("/flats/{listingId}")
    @Operation(summary = "Retrieve safe public details of an active published flat")
    public ResponseEntity<ApiResponseDTO<PropertyDetailsResponseDTO>> getFlatDetails(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID listingId
    ) {
        UUID viewerId = UUID.fromString(jwt.getSubject());
        return ResponseEntity.ok(ApiResponseDTO.ok(
                "Flat details fetched",
                discoveryService.getFlatDetails(viewerId, listingId)
        ));
    }

    @GetMapping("/suggestions")
    @Operation(summary = "Get safe autocomplete suggestions for cities, localities, and published titles")
    public ResponseEntity<ApiResponseDTO<List<PropertySuggestionResponseDTO>>> getSuggestions(
            @RequestParam(required = false, defaultValue = "") String query,
            @RequestParam(defaultValue = "8") int limit
    ) {
        return ResponseEntity.ok(ApiResponseDTO.ok(
                "Suggestions fetched",
                discoveryService.getSuggestions(query, limit)
        ));
    }

    @GetMapping("/recommended")
    @Operation(summary = "Get top active flats ordered deterministically by user's discovery preferences")
    public ResponseEntity<ApiResponseDTO<List<PropertyCardResponseDTO>>> getRecommended(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(defaultValue = "6") int limit
    ) {
        UUID viewerId = UUID.fromString(jwt.getSubject());
        return ResponseEntity.ok(ApiResponseDTO.ok(
                "Recommended flats fetched",
                discoveryService.getRecommendedFlats(viewerId, limit)
        ));
    }
}
