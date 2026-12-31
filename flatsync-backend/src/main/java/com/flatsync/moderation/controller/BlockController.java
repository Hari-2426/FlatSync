package com.flatsync.moderation.controller;

import com.flatsync.common.responsedtos.ApiResponseDTO;
import com.flatsync.moderation.responsedtos.BlockedUserResponseDTO;
import com.flatsync.moderation.service.ModerationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/blocks")
@RequiredArgsConstructor
@Tag(name = "Blocking", description = "Block and unblock users across flatmate discovery")
@SecurityRequirement(name = "bearerAuth")
public class BlockController {

    private final ModerationService moderationService;

    @PostMapping("/{profileId}")
    @Operation(summary = "Block a user profile (terminates active connections, requests, and saved records)")
    public ResponseEntity<ApiResponseDTO<Void>> block(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID profileId
    ) {
        UUID userId = UUID.fromString(jwt.getSubject());
        moderationService.blockProfile(userId, profileId);
        return ResponseEntity.ok(ApiResponseDTO.ok("User blocked"));
    }

    @GetMapping
    @Operation(summary = "List users currently blocked by the authenticated user")
    public ResponseEntity<ApiResponseDTO<List<BlockedUserResponseDTO>>> list(@AuthenticationPrincipal Jwt jwt) {
        UUID userId = UUID.fromString(jwt.getSubject());
        return ResponseEntity.ok(ApiResponseDTO.ok("Blocked users fetched", moderationService.listBlocked(userId)));
    }

    @DeleteMapping("/{profileId}")
    @Operation(summary = "Unblock a user (does not restore previous connections or saved profiles)")
    public ResponseEntity<ApiResponseDTO<Void>> unblock(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID profileId
    ) {
        UUID userId = UUID.fromString(jwt.getSubject());
        moderationService.unblockProfile(userId, profileId);
        return ResponseEntity.ok(ApiResponseDTO.ok("User unblocked"));
    }
}
