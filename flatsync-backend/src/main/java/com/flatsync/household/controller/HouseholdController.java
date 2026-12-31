package com.flatsync.household.controller;

import com.flatsync.common.responsedtos.ApiResponseDTO;
import com.flatsync.household.requestdtos.CreateHouseholdRequestDTO;
import com.flatsync.household.requestdtos.UpdateHouseholdRequestDTO;
import com.flatsync.household.responsedtos.HouseholdResponseDTO;
import com.flatsync.household.responsedtos.HouseholdSummaryResponseDTO;
import com.flatsync.household.service.HouseholdService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/households")
@RequiredArgsConstructor
@Tag(name = "Households", description = "Manage shared living households separately from property listings")
@SecurityRequirement(name = "bearerAuth")
public class HouseholdController {

    private final HouseholdService householdService;

    @GetMapping("/me")
    @Operation(summary = "Retrieve the authenticated user's active household, or null if none")
    public ResponseEntity<ApiResponseDTO<HouseholdResponseDTO>> getMyHousehold(@AuthenticationPrincipal Jwt jwt) {
        UUID userId = UUID.fromString(jwt.getSubject());
        return ResponseEntity.ok(ApiResponseDTO.ok("Household fetched", householdService.getMyHousehold(userId)));
    }

    @GetMapping("/{householdId}")
    @Operation(summary = "Retrieve an active household (requires active membership)")
    public ResponseEntity<ApiResponseDTO<HouseholdResponseDTO>> getHousehold(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID householdId
    ) {
        UUID userId = UUID.fromString(jwt.getSubject());
        return ResponseEntity.ok(ApiResponseDTO.ok("Household fetched", householdService.getHousehold(userId, householdId)));
    }

    @GetMapping("/by-listing/{listingId}")
    @Operation(summary = "Retrieve privacy-safe household summary linked to an active listing")
    public ResponseEntity<ApiResponseDTO<HouseholdSummaryResponseDTO>> getByListing(@PathVariable UUID listingId) {
        return ResponseEntity.ok(ApiResponseDTO.ok(
                "Household summary fetched",
                householdService.getSummaryByLinkedListing(listingId)
        ));
    }

    @PostMapping
    @Operation(summary = "Create a new household (creator becomes ADMIN and first active member)")
    public ResponseEntity<ApiResponseDTO<HouseholdResponseDTO>> create(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody CreateHouseholdRequestDTO request
    ) {
        UUID userId = UUID.fromString(jwt.getSubject());
        return ResponseEntity.ok(ApiResponseDTO.ok(
                "Your flat is ready. Invite your flatmates to join.",
                householdService.createHousehold(userId, request)
        ));
    }

    @PatchMapping("/{householdId}")
    @Operation(summary = "Update household details, capacity, or linked listing (admin only)")
    public ResponseEntity<ApiResponseDTO<HouseholdResponseDTO>> update(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID householdId,
            @Valid @RequestBody UpdateHouseholdRequestDTO request
    ) {
        UUID userId = UUID.fromString(jwt.getSubject());
        return ResponseEntity.ok(ApiResponseDTO.ok(
                "Household updated",
                householdService.updateHousehold(userId, householdId, request)
        ));
    }

    @PostMapping("/{householdId}/archive")
    @Operation(summary = "Archive a single-member household and leave (admin only)")
    public ResponseEntity<ApiResponseDTO<Void>> archive(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID householdId
    ) {
        UUID userId = UUID.fromString(jwt.getSubject());
        householdService.archiveHousehold(userId, householdId);
        return ResponseEntity.ok(ApiResponseDTO.ok("Household archived", null));
    }
}
