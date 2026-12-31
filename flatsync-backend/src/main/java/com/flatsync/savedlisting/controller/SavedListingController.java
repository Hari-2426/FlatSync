package com.flatsync.savedlisting.controller;

import com.flatsync.common.responsedtos.ApiResponseDTO;
import com.flatsync.discovery.constants.DiscoveryConstants;
import com.flatsync.discovery.responsedtos.PropertySearchResponseDTO;
import com.flatsync.listing.enums.ListingType;
import com.flatsync.savedlisting.responsedtos.SavedListingActionResponseDTO;
import com.flatsync.savedlisting.responsedtos.SavedListingCountResponseDTO;
import com.flatsync.savedlisting.service.SavedListingService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping(DiscoveryConstants.SAVED_LISTINGS_BASE)
@RequiredArgsConstructor
@Tag(name = "Saved Listings", description = "Persistent per-user shortlist of active published flats")
@SecurityRequirement(name = "bearerAuth")
public class SavedListingController {

    private final SavedListingService savedListingService;

    @PutMapping("/{listingId}")
    @Operation(summary = "Idempotently save an active published flat to the user's shortlist")
    public ResponseEntity<ApiResponseDTO<SavedListingActionResponseDTO>> save(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID listingId
    ) {
        UUID userId = UUID.fromString(jwt.getSubject());
        return ResponseEntity.ok(ApiResponseDTO.ok(
                "Listing saved",
                savedListingService.saveListing(userId, listingId)
        ));
    }

    @DeleteMapping("/{listingId}")
    @Operation(summary = "Idempotently remove a flat from the user's shortlist")
    public ResponseEntity<ApiResponseDTO<SavedListingActionResponseDTO>> unsave(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID listingId
    ) {
        UUID userId = UUID.fromString(jwt.getSubject());
        return ResponseEntity.ok(ApiResponseDTO.ok(
                "Listing removed from saved",
                savedListingService.unsaveListing(userId, listingId)
        ));
    }

    @GetMapping
    @Operation(summary = "Retrieve authenticated user's saved active flats")
    public ResponseEntity<ApiResponseDTO<PropertySearchResponseDTO>> list(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) ListingType listingType,
            @RequestParam(defaultValue = "RECENT") String sort,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "12") int size
    ) {
        UUID userId = UUID.fromString(jwt.getSubject());
        return ResponseEntity.ok(ApiResponseDTO.ok(
                "Saved listings fetched",
                savedListingService.getSavedListings(userId, search, listingType, sort, page, size)
        ));
    }

    @GetMapping("/count")
    @Operation(summary = "Retrieve authenticated user's active saved flat count")
    public ResponseEntity<ApiResponseDTO<SavedListingCountResponseDTO>> count(
            @AuthenticationPrincipal Jwt jwt
    ) {
        UUID userId = UUID.fromString(jwt.getSubject());
        return ResponseEntity.ok(ApiResponseDTO.ok(
                "Saved count fetched",
                savedListingService.getSavedCount(userId)
        ));
    }

    @GetMapping("/ids")
    @Operation(summary = "Retrieve IDs of active flats saved by the authenticated user")
    public ResponseEntity<ApiResponseDTO<List<UUID>>> ids(
            @AuthenticationPrincipal Jwt jwt
    ) {
        UUID userId = UUID.fromString(jwt.getSubject());
        return ResponseEntity.ok(ApiResponseDTO.ok(
                "Saved IDs fetched",
                savedListingService.getSavedIds(userId)
        ));
    }
}
