package com.flatsync.household.controller;

import com.flatsync.common.responsedtos.ApiResponseDTO;
import com.flatsync.household.requestdtos.UpdateHouseholdRuleRequestDTO;
import com.flatsync.household.responsedtos.HouseholdRuleResponseDTO;
import com.flatsync.household.service.HouseholdRuleService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/households/{householdId}/rules")
@RequiredArgsConstructor
@Tag(name = "Household Rules", description = "Structured shared living house rules")
@SecurityRequirement(name = "bearerAuth")
public class HouseholdRuleController {

    private final HouseholdRuleService ruleService;

    @GetMapping
    @Operation(summary = "View house rules (active members)")
    public ResponseEntity<ApiResponseDTO<List<HouseholdRuleResponseDTO>>> getRules(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID householdId
    ) {
        UUID userId = UUID.fromString(jwt.getSubject());
        return ResponseEntity.ok(ApiResponseDTO.ok("House rules fetched", ruleService.getRules(userId, householdId)));
    }

    @PutMapping
    @Operation(summary = "Replace household rules (admin only)")
    public ResponseEntity<ApiResponseDTO<List<HouseholdRuleResponseDTO>>> replace(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID householdId,
            @Valid @RequestBody UpdateHouseholdRuleRequestDTO request
    ) {
        UUID adminId = UUID.fromString(jwt.getSubject());
        return ResponseEntity.ok(ApiResponseDTO.ok(
                "House rules updated",
                ruleService.replaceRules(adminId, householdId, request)
        ));
    }

    @PostMapping("/import-from-listing")
    @Operation(summary = "Import house rules from the explicitly linked property listing (admin only)")
    public ResponseEntity<ApiResponseDTO<List<HouseholdRuleResponseDTO>>> importFromListing(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID householdId
    ) {
        UUID adminId = UUID.fromString(jwt.getSubject());
        return ResponseEntity.ok(ApiResponseDTO.ok(
                "Rules imported from listing",
                ruleService.importFromLinkedListing(adminId, householdId)
        ));
    }
}
