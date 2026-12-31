package com.flatsync.household.controller;

import com.flatsync.common.responsedtos.ApiResponseDTO;
import com.flatsync.household.requestdtos.JoinHouseholdRequestDTO;
import com.flatsync.household.requestdtos.ReviewJoinRequestDTO;
import com.flatsync.household.responsedtos.HouseholdJoinRequestResponseDTO;
import com.flatsync.household.service.HouseholdJoinRequestService;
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
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/households")
@RequiredArgsConstructor
@Tag(name = "Household Join Requests", description = "Explicit-consent household applications and concurrency-safe approvals")
@SecurityRequirement(name = "bearerAuth")
public class HouseholdJoinRequestController {

    private final HouseholdJoinRequestService joinRequestService;

    @PostMapping("/join-requests")
    @Operation(summary = "Submit a request to join a household via invitation token, code, or eligible listing")
    public ResponseEntity<ApiResponseDTO<HouseholdJoinRequestResponseDTO>> submit(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody JoinHouseholdRequestDTO request
    ) {
        UUID applicantId = UUID.fromString(jwt.getSubject());
        return ResponseEntity.ok(ApiResponseDTO.ok(
                "Join request submitted",
                joinRequestService.submitJoinRequest(applicantId, request)
        ));
    }

    @GetMapping("/join-requests/me")
    @Operation(summary = "List pending join requests submitted by the authenticated user")
    public ResponseEntity<ApiResponseDTO<List<HouseholdJoinRequestResponseDTO>>> myPending(@AuthenticationPrincipal Jwt jwt) {
        UUID applicantId = UUID.fromString(jwt.getSubject());
        return ResponseEntity.ok(ApiResponseDTO.ok(
                "Pending join requests fetched",
                joinRequestService.listMyPending(applicantId)
        ));
    }

    @GetMapping("/{householdId}/join-requests")
    @Operation(summary = "List incoming pending join requests with group compatibility (admin only)")
    public ResponseEntity<ApiResponseDTO<List<HouseholdJoinRequestResponseDTO>>> listForHousehold(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID householdId
    ) {
        UUID adminId = UUID.fromString(jwt.getSubject());
        return ResponseEntity.ok(ApiResponseDTO.ok(
                "Join requests fetched",
                joinRequestService.listForHousehold(adminId, householdId)
        ));
    }

    @PatchMapping("/{householdId}/join-requests/{requestId}")
    @Operation(summary = "Approve or decline a join request transactionally with capacity lock (admin only)")
    public ResponseEntity<ApiResponseDTO<HouseholdJoinRequestResponseDTO>> review(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID householdId,
            @PathVariable UUID requestId,
            @Valid @RequestBody ReviewJoinRequestDTO request
    ) {
        UUID adminId = UUID.fromString(jwt.getSubject());
        return ResponseEntity.ok(ApiResponseDTO.ok(
                "Join request processed",
                joinRequestService.reviewRequest(adminId, householdId, requestId, request)
        ));
    }

    @DeleteMapping("/join-requests/{requestId}")
    @Operation(summary = "Cancel a pending join request submitted by the authenticated user")
    public ResponseEntity<ApiResponseDTO<Void>> cancel(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID requestId
    ) {
        UUID applicantId = UUID.fromString(jwt.getSubject());
        joinRequestService.cancelRequest(applicantId, requestId);
        return ResponseEntity.ok(ApiResponseDTO.ok("Join request cancelled", null));
    }
}
