package com.flatsync.taskswap.controller;

import com.flatsync.common.responsedtos.ApiResponseDTO;
import com.flatsync.taskswap.requestdtos.CreateTaskSwapRequestDTO;
import com.flatsync.taskswap.responsedtos.TaskSwapResponseDTO;
import com.flatsync.taskswap.service.TaskSwapService;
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
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/task-swaps")
@RequiredArgsConstructor
@Tag(name = "Task Swaps", description = "Mutual consent-based task swapping between household members.")
public class TaskSwapController {

    private final TaskSwapService swapService;

    @PostMapping
    @Operation(summary = "Request a mutual task swap")
    public ResponseEntity<ApiResponseDTO<TaskSwapResponseDTO>> createSwap(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody CreateTaskSwapRequestDTO request
    ) {
        return ResponseEntity.ok(ApiResponseDTO.ok("Swap request sent",
                swapService.createSwap(UUID.fromString(jwt.getSubject()), request)));
    }

    @GetMapping
    @Operation(summary = "List incoming and outgoing swap requests for the current user")
    public ResponseEntity<ApiResponseDTO<List<TaskSwapResponseDTO>>> listSwaps(@AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.ok(ApiResponseDTO.ok("Swap requests loaded",
                swapService.listSwaps(UUID.fromString(jwt.getSubject()))));
    }

    @PostMapping("/{swapId}/accept")
    @Operation(summary = "Accept a pending swap request and exchange task assignments atomically")
    public ResponseEntity<ApiResponseDTO<TaskSwapResponseDTO>> acceptSwap(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID swapId
    ) {
        return ResponseEntity.ok(ApiResponseDTO.ok("Swap accepted",
                swapService.acceptSwap(UUID.fromString(jwt.getSubject()), swapId)));
    }

    @PostMapping("/{swapId}/reject")
    @Operation(summary = "Decline a pending swap request")
    public ResponseEntity<ApiResponseDTO<TaskSwapResponseDTO>> rejectSwap(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID swapId
    ) {
        return ResponseEntity.ok(ApiResponseDTO.ok("Swap declined",
                swapService.rejectSwap(UUID.fromString(jwt.getSubject()), swapId)));
    }

    @PostMapping("/{swapId}/cancel")
    @Operation(summary = "Cancel an outgoing pending swap request")
    public ResponseEntity<ApiResponseDTO<TaskSwapResponseDTO>> cancelSwap(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID swapId
    ) {
        return ResponseEntity.ok(ApiResponseDTO.ok("Swap cancelled",
                swapService.cancelSwap(UUID.fromString(jwt.getSubject()), swapId)));
    }
}
