package com.flatsync.household.controller;

import com.flatsync.common.responsedtos.ApiResponseDTO;
import com.flatsync.household.requestdtos.TransferAdminRequestDTO;
import com.flatsync.household.responsedtos.AdminTransferResponseDTO;
import com.flatsync.household.responsedtos.HouseholdMemberResponseDTO;
import com.flatsync.household.service.HouseholdMemberService;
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
@Tag(name = "Household Members", description = "Active members, leaving, removal, and consent-based admin transfers")
@SecurityRequirement(name = "bearerAuth")
public class HouseholdMemberController {

    private final HouseholdMemberService memberService;

    @GetMapping("/{householdId}/members")
    @Operation(summary = "List active household members")
    public ResponseEntity<ApiResponseDTO<List<HouseholdMemberResponseDTO>>> list(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID householdId
    ) {
        UUID userId = UUID.fromString(jwt.getSubject());
        return ResponseEntity.ok(ApiResponseDTO.ok("Members fetched", memberService.getMembers(userId, householdId)));
    }

    @DeleteMapping("/{householdId}/members/{targetUserId}")
    @Operation(summary = "Remove a member from the household (admin only)")
    public ResponseEntity<ApiResponseDTO<Void>> remove(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID householdId,
            @PathVariable UUID targetUserId
    ) {
        UUID adminId = UUID.fromString(jwt.getSubject());
        memberService.removeMember(adminId, householdId, targetUserId);
        return ResponseEntity.ok(ApiResponseDTO.ok("Member removed", null));
    }

    @PostMapping("/{householdId}/leave")
    @Operation(summary = "Leave the household (admin must transfer ownership or archive if last member)")
    public ResponseEntity<ApiResponseDTO<Void>> leave(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID householdId
    ) {
        UUID userId = UUID.fromString(jwt.getSubject());
        memberService.leaveHousehold(userId, householdId);
        return ResponseEntity.ok(ApiResponseDTO.ok("You left the household", null));
    }

    @PostMapping("/{householdId}/admin-transfer")
    @Operation(summary = "Request consent-based admin ownership transfer to another active member")
    public ResponseEntity<ApiResponseDTO<AdminTransferResponseDTO>> requestTransfer(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID householdId,
            @Valid @RequestBody TransferAdminRequestDTO request
    ) {
        UUID adminId = UUID.fromString(jwt.getSubject());
        return ResponseEntity.ok(ApiResponseDTO.ok(
                "Admin transfer request sent",
                memberService.requestAdminTransfer(adminId, householdId, request)
        ));
    }

    @GetMapping("/admin-transfers/me")
    @Operation(summary = "Check if the authenticated user has a pending incoming admin transfer request")
    public ResponseEntity<ApiResponseDTO<AdminTransferResponseDTO>> pendingTransfer(@AuthenticationPrincipal Jwt jwt) {
        UUID userId = UUID.fromString(jwt.getSubject());
        return ResponseEntity.ok(ApiResponseDTO.ok("Transfer checked", memberService.getPendingTransferForUser(userId)));
    }

    @PostMapping("/admin-transfers/{transferId}/respond")
    @Operation(summary = "Accept or decline a pending admin transfer request")
    public ResponseEntity<ApiResponseDTO<AdminTransferResponseDTO>> respond(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID transferId,
            @RequestParam String action
    ) {
        UUID userId = UUID.fromString(jwt.getSubject());
        return ResponseEntity.ok(ApiResponseDTO.ok(
                "Admin transfer updated",
                memberService.respondToAdminTransfer(userId, transferId, action)
        ));
    }

    @DeleteMapping("/admin-transfers/{transferId}")
    @Operation(summary = "Cancel a pending admin transfer request (current admin only)")
    public ResponseEntity<ApiResponseDTO<Void>> cancelTransfer(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID transferId
    ) {
        UUID adminId = UUID.fromString(jwt.getSubject());
        memberService.cancelAdminTransfer(adminId, transferId);
        return ResponseEntity.ok(ApiResponseDTO.ok("Admin transfer cancelled", null));
    }
}
