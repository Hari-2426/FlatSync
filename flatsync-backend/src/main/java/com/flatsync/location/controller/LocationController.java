package com.flatsync.location.controller;

import com.flatsync.common.responsedtos.ApiResponseDTO;
import com.flatsync.location.constants.LocationConstants;
import com.flatsync.location.requestdtos.ReverseGeocodeRequestDTO;
import com.flatsync.location.requestdtos.UpdateSearchLocationRequestDTO;
import com.flatsync.location.responsedtos.LocationResponseDTO;
import com.flatsync.location.responsedtos.LocationSuggestionResponseDTO;
import com.flatsync.location.responsedtos.RecentLocationResponseDTO;
import com.flatsync.location.responsedtos.SearchLocationResponseDTO;
import com.flatsync.location.service.GeocodingService;
import com.flatsync.location.service.LocationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping(LocationConstants.LOCATIONS_BASE)
@RequiredArgsConstructor
@Tag(name = "Locations", description = "Indian city reference search, recent location history, selected search city, and city-level reverse geocoding")
@SecurityRequirement(name = "bearerAuth")
public class LocationController {

    private final LocationService locationService;
    private final GeocodingService geocodingService;

    @GetMapping("/search")
    @Operation(summary = "Search Indian cities (even with zero listings), localities, and optionally active property titles")
    public ResponseEntity<ApiResponseDTO<List<LocationSuggestionResponseDTO>>> search(
            @RequestParam(required = false, defaultValue = "") String query,
            @RequestParam(defaultValue = "false") boolean includeProperties,
            @RequestParam(defaultValue = "10") int limit
    ) {
        return ResponseEntity.ok(ApiResponseDTO.ok(
                "Locations fetched",
                locationService.searchLocations(query, includeProperties, limit)
        ));
    }

    @GetMapping("/popular")
    @Operation(summary = "Retrieve curated popular Indian cities")
    public ResponseEntity<ApiResponseDTO<List<LocationResponseDTO>>> popular() {
        return ResponseEntity.ok(ApiResponseDTO.ok(
                "Popular cities fetched",
                locationService.getPopularCities()
        ));
    }

    @GetMapping("/selected")
    @Operation(summary = "Retrieve authenticated user's last explicitly selected search location (CITY or ALL_CITIES)")
    public ResponseEntity<ApiResponseDTO<SearchLocationResponseDTO>> getSelected(
            @AuthenticationPrincipal Jwt jwt
    ) {
        UUID userId = UUID.fromString(jwt.getSubject());
        return ResponseEntity.ok(ApiResponseDTO.ok(
                "Selected location fetched",
                locationService.getSelectedLocation(userId)
        ));
    }

    @PutMapping("/selected")
    @Operation(summary = "Persist user's manually selected search location without modifying profile or discovery preferences")
    public ResponseEntity<ApiResponseDTO<SearchLocationResponseDTO>> updateSelected(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody UpdateSearchLocationRequestDTO request
    ) {
        UUID userId = UUID.fromString(jwt.getSubject());
        return ResponseEntity.ok(ApiResponseDTO.ok(
                "Search location updated",
                locationService.updateSelectedLocation(userId, request)
        ));
    }

    @GetMapping("/recent")
    @Operation(summary = "Retrieve up to 5 recent committed locations for the authenticated user")
    public ResponseEntity<ApiResponseDTO<List<RecentLocationResponseDTO>>> getRecent(
            @AuthenticationPrincipal Jwt jwt
    ) {
        UUID userId = UUID.fromString(jwt.getSubject());
        return ResponseEntity.ok(ApiResponseDTO.ok(
                "Recent locations fetched",
                locationService.getRecentLocations(userId)
        ));
    }

    @DeleteMapping("/recent/{id}")
    @Operation(summary = "Remove a single recent location entry")
    public ResponseEntity<ApiResponseDTO<Void>> removeRecent(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID id
    ) {
        UUID userId = UUID.fromString(jwt.getSubject());
        locationService.removeRecentLocation(userId, id);
        return ResponseEntity.ok(ApiResponseDTO.ok("Recent location removed"));
    }

    @DeleteMapping("/recent")
    @Operation(summary = "Clear recent location history for the authenticated user")
    public ResponseEntity<ApiResponseDTO<Void>> clearRecent(
            @AuthenticationPrincipal Jwt jwt
    ) {
        UUID userId = UUID.fromString(jwt.getSubject());
        locationService.clearRecentLocations(userId);
        return ResponseEntity.ok(ApiResponseDTO.ok("Recent history cleared"));
    }

    @PostMapping("/reverse-geocode")
    @Operation(summary = "Resolve browser coordinates to city and state (coordinates are never logged or persisted)")
    public ResponseEntity<ApiResponseDTO<LocationResponseDTO>> reverseGeocode(
            @Valid @RequestBody ReverseGeocodeRequestDTO request
    ) {
        return ResponseEntity.ok(ApiResponseDTO.ok(
                "Location resolved",
                geocodingService.reverseGeocode(request)
        ));
    }
}
