package com.flatsync.settlement.controller;

import com.flatsync.common.responsedtos.ApiResponseDTO;
import com.flatsync.settlement.requestdtos.ConfirmSettlementRequestDTO;
import com.flatsync.settlement.requestdtos.CreateSettlementRequestDTO;
import com.flatsync.settlement.requestdtos.RejectSettlementRequestDTO;
import com.flatsync.settlement.requestdtos.SettlementCorrectionRequestDTO;
import com.flatsync.settlement.responsedtos.SettlementHistoryResponseDTO;
import com.flatsync.settlement.responsedtos.SettlementResponseDTO;
import com.flatsync.settlement.service.SettlementCorrectionService;
import com.flatsync.settlement.service.SettlementService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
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
@RequestMapping("/api/v1/settlements")
@RequiredArgsConstructor
@Tag(name = "Settlements", description = "Receiver-confirmed external payment records and compensating corrections.")
public class SettlementController {

    private final SettlementService settlementService;
    private final SettlementCorrectionService correctionService;

    @PostMapping
    @Operation(summary = "Record an external payment awaiting receiver confirmation")
    public ResponseEntity<ApiResponseDTO<SettlementResponseDTO>> create(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody CreateSettlementRequestDTO request
    ) {
        return ResponseEntity.ok(ApiResponseDTO.ok("Payment recorded for confirmation",
                settlementService.createSettlement(UUID.fromString(jwt.getSubject()), request)));
    }

    @GetMapping
    @Operation(summary = "List settlements involving the current user")
    public ResponseEntity<ApiResponseDTO<List<SettlementResponseDTO>>> list(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(defaultValue = "ALL") String status
    ) {
        return ResponseEntity.ok(ApiResponseDTO.ok("Settlements loaded",
                settlementService.listSettlements(UUID.fromString(jwt.getSubject()), status)));
    }

    @GetMapping("/{settlementId}")
    @Operation(summary = "Get settlement details and activity history")
    public ResponseEntity<ApiResponseDTO<SettlementHistoryResponseDTO>> details(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID settlementId
    ) {
        return ResponseEntity.ok(ApiResponseDTO.ok("Settlement details loaded",
                settlementService.getSettlementDetails(UUID.fromString(jwt.getSubject()), settlementId)));
    }

    @PostMapping("/{settlementId}/confirm")
    @Operation(summary = "Receiver confirms payment received and posts balanced ledger entry")
    public ResponseEntity<ApiResponseDTO<SettlementResponseDTO>> confirm(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID settlementId,
            @Valid @RequestBody(required = false) ConfirmSettlementRequestDTO request
    ) {
        return ResponseEntity.ok(ApiResponseDTO.ok("Payment confirmed",
                settlementService.confirmSettlement(UUID.fromString(jwt.getSubject()), settlementId,
                        request != null ? request.getNote() : null)));
    }

    @PostMapping("/{settlementId}/reject")
    @Operation(summary = "Receiver rejects pending payment record")
    public ResponseEntity<ApiResponseDTO<SettlementResponseDTO>> reject(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID settlementId,
            @Valid @RequestBody(required = false) RejectSettlementRequestDTO request
    ) {
        return ResponseEntity.ok(ApiResponseDTO.ok("Payment rejected",
                settlementService.rejectSettlement(UUID.fromString(jwt.getSubject()), settlementId,
                        request != null ? request.getReason() : null)));
    }

    @PostMapping("/{settlementId}/cancel")
    @Operation(summary = "Sender cancels pending payment record")
    public ResponseEntity<ApiResponseDTO<SettlementResponseDTO>> cancel(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID settlementId
    ) {
        return ResponseEntity.ok(ApiResponseDTO.ok("Payment cancelled",
                settlementService.cancelSettlement(UUID.fromString(jwt.getSubject()), settlementId)));
    }

    @PostMapping("/{settlementId}/corrections")
    @Operation(summary = "Request a mutually approved compensating correction for a confirmed settlement")
    public ResponseEntity<ApiResponseDTO<SettlementResponseDTO>> requestCorrection(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID settlementId,
            @Valid @RequestBody SettlementCorrectionRequestDTO request
    ) {
        return ResponseEntity.ok(ApiResponseDTO.ok("Correction requested",
                correctionService.requestCorrection(UUID.fromString(jwt.getSubject()), settlementId, request)));
    }

    @PostMapping("/corrections/{correctionId}/confirm")
    @Operation(summary = "Confirm a pending settlement correction (other participant only)")
    public ResponseEntity<ApiResponseDTO<SettlementResponseDTO>> confirmCorrection(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID correctionId
    ) {
        return ResponseEntity.ok(ApiResponseDTO.ok("Correction confirmed",
                correctionService.confirmCorrection(UUID.fromString(jwt.getSubject()), correctionId)));
    }

    @PostMapping("/corrections/{correctionId}/reject")
    @Operation(summary = "Reject a pending settlement correction")
    public ResponseEntity<ApiResponseDTO<SettlementResponseDTO>> rejectCorrection(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID correctionId
    ) {
        return ResponseEntity.ok(ApiResponseDTO.ok("Correction rejected",
                correctionService.rejectCorrection(UUID.fromString(jwt.getSubject()), correctionId)));
    }
}
