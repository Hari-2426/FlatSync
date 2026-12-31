package com.flatsync.balance.controller;

import com.flatsync.balance.responsedtos.BalanceBreakdownResponseDTO;
import com.flatsync.balance.responsedtos.BalanceResponseDTO;
import com.flatsync.balance.responsedtos.SuggestedSettlementResponseDTO;
import com.flatsync.balance.service.BalanceService;
import com.flatsync.common.responsedtos.ApiResponseDTO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/balances")
@RequiredArgsConstructor
@Tag(name = "Balances", description = "Immutable ledger-derived balances and greedy debt simplification.")
public class BalanceController {

    private final BalanceService balanceService;

    @GetMapping("/me")
    @Operation(summary = "Get current member and household balances with suggested settlements")
    public ResponseEntity<ApiResponseDTO<BalanceResponseDTO>> getMe(@AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.ok(ApiResponseDTO.ok("Balances loaded",
                balanceService.getMyBalances(UUID.fromString(jwt.getSubject()))));
    }

    @GetMapping("/summary")
    @Operation(summary = "Alias for balance summary")
    public ResponseEntity<ApiResponseDTO<BalanceResponseDTO>> getSummary(@AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.ok(ApiResponseDTO.ok("Balance summary loaded",
                balanceService.getMyBalances(UUID.fromString(jwt.getSubject()))));
    }

    @GetMapping("/breakdown")
    @Operation(summary = "Get immutable ledger entry breakdown for current user")
    public ResponseEntity<ApiResponseDTO<List<BalanceBreakdownResponseDTO>>> getBreakdown(@AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.ok(ApiResponseDTO.ok("Balance breakdown loaded",
                balanceService.getMyBreakdown(UUID.fromString(jwt.getSubject()))));
    }

    @GetMapping("/suggestions")
    @Operation(summary = "Get greedy debt-simplification payment suggestions")
    public ResponseEntity<ApiResponseDTO<List<SuggestedSettlementResponseDTO>>> getSuggestions(@AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.ok(ApiResponseDTO.ok("Settlement suggestions loaded",
                balanceService.getSuggestions(UUID.fromString(jwt.getSubject()))));
    }
}
