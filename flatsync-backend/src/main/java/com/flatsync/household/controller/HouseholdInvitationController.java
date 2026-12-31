package com.flatsync.household.controller;

import com.flatsync.common.responsedtos.ApiResponseDTO;
import com.flatsync.household.requestdtos.CreateInvitationRequestDTO;
import com.flatsync.household.responsedtos.HouseholdInvitationResponseDTO;
import com.flatsync.household.service.HouseholdInvitationService;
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
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/households")
@RequiredArgsConstructor
@Tag(name = "Household Invitations", description = "Hashed secure invitation codes, links, and direct invitations")
@SecurityRequirement(name = "bearerAuth")
public class HouseholdInvitationController {

    private final HouseholdInvitationService invitationService;

    @PostMapping("/{householdId}/invitations")
    @Operation(summary = "Generate a hashed 48-hour invitation code/link or direct invite (admin only)")
    public ResponseEntity<ApiResponseDTO<HouseholdInvitationResponseDTO>> create(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID householdId,
            @Valid @RequestBody(required = false) CreateInvitationRequestDTO request
    ) {
        UUID adminId = UUID.fromString(jwt.getSubject());
        return ResponseEntity.ok(ApiResponseDTO.ok(
                "Invitation created",
                invitationService.createInvitation(adminId, householdId, request)
        ));
    }

    @GetMapping("/{householdId}/invitations")
    @Operation(summary = "List invitations for a household (admin only; never exposes stored secrets)")
    public ResponseEntity<ApiResponseDTO<List<HouseholdInvitationResponseDTO>>> list(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID householdId
    ) {
        UUID adminId = UUID.fromString(jwt.getSubject());
        return ResponseEntity.ok(ApiResponseDTO.ok(
                "Invitations fetched",
                invitationService.listHouseholdInvitations(adminId, householdId)
        ));
    }

    @GetMapping("/invitations/me")
    @Operation(summary = "List pending direct invitations for the authenticated user")
    public ResponseEntity<ApiResponseDTO<List<HouseholdInvitationResponseDTO>>> myPending(@AuthenticationPrincipal Jwt jwt) {
        UUID userId = UUID.fromString(jwt.getSubject());
        return ResponseEntity.ok(ApiResponseDTO.ok(
                "Pending invitations fetched",
                invitationService.listMyPendingInvitations(userId)
        ));
    }

    @GetMapping("/invitations/preview")
    @Operation(summary = "Preview household details safely using an invitation token or code")
    public ResponseEntity<ApiResponseDTO<HouseholdInvitationResponseDTO>> preview(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(required = false) String token,
            @RequestParam(required = false) String code
    ) {
        UUID viewerId = UUID.fromString(jwt.getSubject());
        HouseholdInvitationResponseDTO res = (token != null && !token.isBlank())
                ? invitationService.previewByToken(viewerId, token)
                : invitationService.previewByCode(viewerId, code);
        return ResponseEntity.ok(ApiResponseDTO.ok("Invitation preview ready", res));
    }

    @DeleteMapping("/{householdId}/invitations/{invitationId}")
    @Operation(summary = "Revoke an active invitation (admin only)")
    public ResponseEntity<ApiResponseDTO<Void>> revoke(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID householdId,
            @PathVariable UUID invitationId
    ) {
        UUID adminId = UUID.fromString(jwt.getSubject());
        invitationService.revokeInvitation(adminId, householdId, invitationId);
        return ResponseEntity.ok(ApiResponseDTO.ok("Invitation revoked", null));
    }
}
