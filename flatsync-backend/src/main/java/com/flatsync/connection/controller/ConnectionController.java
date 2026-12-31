package com.flatsync.connection.controller;

import com.flatsync.common.responsedtos.ApiResponseDTO;
import com.flatsync.connection.responsedtos.ConnectionActionResponseDTO;
import com.flatsync.connection.responsedtos.ConnectionCountsResponseDTO;
import com.flatsync.connection.responsedtos.ConnectionRequestResponseDTO;
import com.flatsync.connection.service.ConnectionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/connections")
@RequiredArgsConstructor
@Tag(name = "Connections", description = "Concurrency-safe flatmate connection requests and mutual connections")
@SecurityRequirement(name = "bearerAuth")
public class ConnectionController {

    private final ConnectionService connectionService;

    @PostMapping("/requests/{profileId}")
    @Operation(summary = "Send a connection request to a visible non-blocked flatmate profile")
    public ResponseEntity<ApiResponseDTO<ConnectionActionResponseDTO>> sendRequest(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID profileId
    ) {
        UUID userId = UUID.fromString(jwt.getSubject());
        return ResponseEntity.ok(ApiResponseDTO.ok("Connection request sent", connectionService.sendRequest(userId, profileId)));
    }

    @GetMapping("/requests/received")
    @Operation(summary = "List incoming pending connection requests")
    public ResponseEntity<ApiResponseDTO<Map<String, Object>>> received(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "12") int size
    ) {
        UUID userId = UUID.fromString(jwt.getSubject());
        return ResponseEntity.ok(ApiResponseDTO.ok("Received requests fetched",
                toPageMap(connectionService.getReceivedRequests(userId, page, size))));
    }

    @GetMapping("/requests/sent")
    @Operation(summary = "List outgoing pending connection requests")
    public ResponseEntity<ApiResponseDTO<Map<String, Object>>> sent(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "12") int size
    ) {
        UUID userId = UUID.fromString(jwt.getSubject());
        return ResponseEntity.ok(ApiResponseDTO.ok("Sent requests fetched",
                toPageMap(connectionService.getSentRequests(userId, page, size))));
    }

    @GetMapping("/requests/count")
    @Operation(summary = "Retrieve pending incoming and outgoing request counts")
    public ResponseEntity<ApiResponseDTO<ConnectionCountsResponseDTO>> counts(@AuthenticationPrincipal Jwt jwt) {
        UUID userId = UUID.fromString(jwt.getSubject());
        return ResponseEntity.ok(ApiResponseDTO.ok("Counts fetched", connectionService.getCounts(userId)));
    }

    @PatchMapping("/requests/{requestId}/accept")
    @Operation(summary = "Accept an incoming pending connection request")
    public ResponseEntity<ApiResponseDTO<ConnectionActionResponseDTO>> accept(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID requestId
    ) {
        UUID userId = UUID.fromString(jwt.getSubject());
        return ResponseEntity.ok(ApiResponseDTO.ok("Request accepted", connectionService.acceptRequest(userId, requestId)));
    }

    @PatchMapping("/requests/{requestId}/decline")
    @Operation(summary = "Decline an incoming pending connection request")
    public ResponseEntity<ApiResponseDTO<ConnectionActionResponseDTO>> decline(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID requestId
    ) {
        UUID userId = UUID.fromString(jwt.getSubject());
        return ResponseEntity.ok(ApiResponseDTO.ok("Request declined", connectionService.declineRequest(userId, requestId)));
    }

    @DeleteMapping("/requests/{requestId}")
    @Operation(summary = "Cancel an outgoing pending connection request")
    public ResponseEntity<ApiResponseDTO<ConnectionActionResponseDTO>> cancel(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID requestId
    ) {
        UUID userId = UUID.fromString(jwt.getSubject());
        return ResponseEntity.ok(ApiResponseDTO.ok("Request cancelled", connectionService.cancelRequest(userId, requestId)));
    }

    @GetMapping
    @Operation(summary = "List mutually accepted connections")
    public ResponseEntity<ApiResponseDTO<Map<String, Object>>> connections(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "12") int size
    ) {
        UUID userId = UUID.fromString(jwt.getSubject());
        return ResponseEntity.ok(ApiResponseDTO.ok("Connections fetched",
                toPageMap(connectionService.getConnections(userId, search, page, size))));
    }

    @DeleteMapping("/{connectionId}")
    @Operation(summary = "Remove a mutual connection")
    public ResponseEntity<ApiResponseDTO<ConnectionActionResponseDTO>> remove(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID connectionId
    ) {
        UUID userId = UUID.fromString(jwt.getSubject());
        return ResponseEntity.ok(ApiResponseDTO.ok("Connection removed", connectionService.removeConnection(userId, connectionId)));
    }

    private Map<String, Object> toPageMap(Page<ConnectionRequestResponseDTO> page) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("items", page.getContent());
        body.put("page", page.getNumber());
        body.put("size", page.getSize());
        body.put("totalElements", page.getTotalElements());
        body.put("totalPages", page.getTotalPages());
        body.put("hasNext", page.hasNext());
        return body;
    }
}
