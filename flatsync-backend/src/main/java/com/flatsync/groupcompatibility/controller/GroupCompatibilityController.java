package com.flatsync.groupcompatibility.controller;

import com.flatsync.common.responsedtos.ApiResponseDTO;
import com.flatsync.groupcompatibility.responsedtos.GroupCompatibilityResponseDTO;
import com.flatsync.groupcompatibility.service.GroupCompatibilityService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/group-compatibility")
@RequiredArgsConstructor
@Tag(name = "Group Compatibility", description = "Privacy-safe household lifestyle compatibility matching")
@SecurityRequirement(name = "bearerAuth")
public class GroupCompatibilityController {

    private final GroupCompatibilityService groupCompatibilityService;

    @GetMapping("/listings/{listingId}")
    @Operation(summary = "Retrieve household match score for a shared listing explicitly linked to a household")
    public ResponseEntity<ApiResponseDTO<GroupCompatibilityResponseDTO>> forListing(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID listingId
    ) {
        UUID userId = UUID.fromString(jwt.getSubject());
        return ResponseEntity.ok(ApiResponseDTO.ok(
                "Household compatibility fetched",
                groupCompatibilityService.computeForLinkedListing(listingId, userId)
        ));
    }

    @GetMapping("/flatmates/{profileId}")
    @Operation(summary = "Check personal + household compatibility for an eligible visible flatmate profile (admin only)")
    public ResponseEntity<ApiResponseDTO<GroupCompatibilityResponseDTO>> forFlatmate(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID profileId
    ) {
        UUID adminId = UUID.fromString(jwt.getSubject());
        return ResponseEntity.ok(ApiResponseDTO.ok(
                "Compatibility comparison fetched",
                groupCompatibilityService.computeForFlatmateProfile(adminId, profileId)
        ));
    }
}
