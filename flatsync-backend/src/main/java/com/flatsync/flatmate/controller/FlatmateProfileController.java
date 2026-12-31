package com.flatsync.flatmate.controller;

import com.flatsync.common.responsedtos.ApiResponseDTO;
import com.flatsync.flatmate.requestdtos.UpdateFlatmateProfileRequestDTO;
import com.flatsync.flatmate.requestdtos.UpdateVisibilityRequestDTO;
import com.flatsync.flatmate.responsedtos.FlatmateProfilePreviewResponseDTO;
import com.flatsync.flatmate.responsedtos.FlatmateProfileResponseDTO;
import com.flatsync.flatmate.service.FlatmateProfileService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/flatmates/me")
@RequiredArgsConstructor
@Tag(name = "Flatmate Profile", description = "Self-service flatmate discovery profile and visibility controls")
@SecurityRequirement(name = "bearerAuth")
public class FlatmateProfileController {

    private final FlatmateProfileService profileService;

    @GetMapping
    @Operation(summary = "Fetch current user's flatmate discovery profile, overrides, and preview")
    public ResponseEntity<ApiResponseDTO<FlatmateProfileResponseDTO>> getMyProfile(
            @AuthenticationPrincipal Jwt jwt
    ) {
        UUID userId = UUID.fromString(jwt.getSubject());
        return ResponseEntity.ok(ApiResponseDTO.ok("Flatmate profile fetched", profileService.getMyProfile(userId)));
    }

    @GetMapping("/preview")
    @Operation(summary = "Read-only public-facing self-preview of current user's flatmate discovery profile")
    public ResponseEntity<ApiResponseDTO<FlatmateProfilePreviewResponseDTO>> getMyPreview(
            @AuthenticationPrincipal Jwt jwt
    ) {
        UUID userId = UUID.fromString(jwt.getSubject());
        return ResponseEntity.ok(ApiResponseDTO.ok("Profile preview fetched", profileService.getMyPreview(userId)));
    }

    @PutMapping
    @Operation(summary = "Update discovery intent, linked listing, optional overrides, and per-field sharing flags")
    public ResponseEntity<ApiResponseDTO<FlatmateProfileResponseDTO>> updateMyProfile(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody UpdateFlatmateProfileRequestDTO request
    ) {
        UUID userId = UUID.fromString(jwt.getSubject());
        return ResponseEntity.ok(ApiResponseDTO.ok("Discovery profile saved", profileService.updateMyProfile(userId, request)));
    }

    @PatchMapping("/visibility")
    @Operation(summary = "Toggle discovery visibility (HIDDEN / VISIBLE)")
    public ResponseEntity<ApiResponseDTO<FlatmateProfileResponseDTO>> updateVisibility(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody UpdateVisibilityRequestDTO request
    ) {
        UUID userId = UUID.fromString(jwt.getSubject());
        return ResponseEntity.ok(ApiResponseDTO.ok("Visibility updated", profileService.updateVisibility(userId, request)));
    }
}
