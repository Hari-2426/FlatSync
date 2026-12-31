package com.flatsync.listing.controller;

import com.flatsync.common.responsedtos.ApiResponseDTO;
import com.flatsync.listing.constants.ListingConstants;
import com.flatsync.listing.responsedtos.ListingAmenityResponseDTO;
import com.flatsync.listing.service.ListingService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping(ListingConstants.LISTINGS_BASE + "/amenities")
@RequiredArgsConstructor
@Tag(name = "Listing Amenities", description = "Normalized property amenity catalog")
@SecurityRequirement(name = "bearerAuth")
public class ListingAmenityController {

    private final ListingService listingService;

    @GetMapping
    @Operation(summary = "Retrieve all active amenities ordered by category")
    public ResponseEntity<ApiResponseDTO<List<ListingAmenityResponseDTO>>> getCatalog() {
        return ResponseEntity.ok(ApiResponseDTO.ok("Amenities fetched", listingService.getAmenitiesCatalog()));
    }
}
