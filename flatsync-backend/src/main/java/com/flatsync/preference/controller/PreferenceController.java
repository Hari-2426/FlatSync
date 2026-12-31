package com.flatsync.preference.controller;

import com.flatsync.common.constants.AppConstants;
import com.flatsync.common.responsedtos.ApiResponseDTO;
import com.flatsync.preference.requestdtos.DiscoveryPreferenceRequestDTO;
import com.flatsync.preference.requestdtos.LifestylePreferenceRequestDTO;
import com.flatsync.preference.responsedtos.DiscoveryPreferenceResponseDTO;
import com.flatsync.preference.responsedtos.LifestylePreferenceResponseDTO;
import com.flatsync.preference.service.PreferenceService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping(AppConstants.API_V1 + "/preferences")
@RequiredArgsConstructor
@Tag(name = "Preferences", description = "Lifestyle and flat discovery preferences")
@SecurityRequirement(name = "bearerAuth")
public class PreferenceController {

    private final PreferenceService preferenceService;

    @GetMapping("/lifestyle")
    @Operation(summary = "Fetch user's lifestyle preferences")
    public ResponseEntity<ApiResponseDTO<LifestylePreferenceResponseDTO>> getLifestyle(
            @AuthenticationPrincipal Jwt jwt
    ) {
        UUID userId = UUID.fromString(jwt.getSubject());
        return ResponseEntity.ok(ApiResponseDTO.ok("Lifestyle preferences fetched",
                preferenceService.getLifestylePreferences(userId)));
    }

    @PutMapping("/lifestyle")
    @Operation(summary = "Save or update user's lifestyle preferences (all fields optional)")
    public ResponseEntity<ApiResponseDTO<LifestylePreferenceResponseDTO>> updateLifestyle(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody LifestylePreferenceRequestDTO request
    ) {
        UUID userId = UUID.fromString(jwt.getSubject());
        return ResponseEntity.ok(ApiResponseDTO.ok("Lifestyle preferences saved",
                preferenceService.updateLifestylePreferences(userId, request)));
    }

    @GetMapping("/discovery")
    @Operation(summary = "Fetch user's location and budget discovery preferences")
    public ResponseEntity<ApiResponseDTO<DiscoveryPreferenceResponseDTO>> getDiscovery(
            @AuthenticationPrincipal Jwt jwt
    ) {
        UUID userId = UUID.fromString(jwt.getSubject());
        return ResponseEntity.ok(ApiResponseDTO.ok("Discovery preferences fetched",
                preferenceService.getDiscoveryPreferences(userId)));
    }

    @PutMapping("/discovery")
    @Operation(summary = "Save or update location, localities, budget, and room preferences")
    public ResponseEntity<ApiResponseDTO<DiscoveryPreferenceResponseDTO>> updateDiscovery(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody DiscoveryPreferenceRequestDTO request
    ) {
        UUID userId = UUID.fromString(jwt.getSubject());
        return ResponseEntity.ok(ApiResponseDTO.ok("Discovery preferences saved",
                preferenceService.updateDiscoveryPreferences(userId, request)));
    }
}
