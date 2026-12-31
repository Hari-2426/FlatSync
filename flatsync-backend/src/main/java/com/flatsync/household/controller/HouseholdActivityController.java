package com.flatsync.household.controller;

import com.flatsync.common.responsedtos.ApiResponseDTO;
import com.flatsync.household.responsedtos.HouseholdActivityPageResponseDTO;
import com.flatsync.household.service.HouseholdActivityService;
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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/households/{householdId}/activity")
@RequiredArgsConstructor
@Tag(name = "Household Activity", description = "Cursor-paginated household activity feed")
@SecurityRequirement(name = "bearerAuth")
public class HouseholdActivityController {

    private final HouseholdActivityService activityService;

    @GetMapping
    @Operation(summary = "Retrieve chronological household activity feed (active members only)")
    public ResponseEntity<ApiResponseDTO<HouseholdActivityPageResponseDTO>> getFeed(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID householdId,
            @RequestParam(required = false) String cursor,
            @RequestParam(required = false) Integer limit
    ) {
        UUID userId = UUID.fromString(jwt.getSubject());
        return ResponseEntity.ok(ApiResponseDTO.ok(
                "Activity fetched",
                activityService.getFeed(userId, householdId, cursor, limit)
        ));
    }
}
