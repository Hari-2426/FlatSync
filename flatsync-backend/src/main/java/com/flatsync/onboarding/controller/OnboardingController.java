package com.flatsync.onboarding.controller;

import com.flatsync.common.constants.AppConstants;
import com.flatsync.common.responsedtos.ApiResponseDTO;
import com.flatsync.onboarding.requestdtos.SkipOnboardingStepRequestDTO;
import com.flatsync.onboarding.responsedtos.OnboardingStatusResponseDTO;
import com.flatsync.onboarding.service.OnboardingService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping(AppConstants.API_V1 + "/onboarding")
@RequiredArgsConstructor
@Tag(name = "Onboarding", description = "Hybrid conditional onboarding workflow status and completion")
@SecurityRequirement(name = "bearerAuth")
public class OnboardingController {

    private final OnboardingService onboardingService;

    @GetMapping("/status")
    @Operation(summary = "Get current user's onboarding progress, active steps, and next route")
    public ResponseEntity<ApiResponseDTO<OnboardingStatusResponseDTO>> getStatus(
            @AuthenticationPrincipal Jwt jwt
    ) {
        UUID userId = UUID.fromString(jwt.getSubject());
        return ResponseEntity.ok(ApiResponseDTO.ok("Onboarding status fetched",
                onboardingService.getStatus(userId)));
    }

    @PostMapping("/skip")
    @Operation(summary = "Explicitly skip an optional onboarding step without clearing saved preferences")
    public ResponseEntity<ApiResponseDTO<OnboardingStatusResponseDTO>> skipStep(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody SkipOnboardingStepRequestDTO request
    ) {
        UUID userId = UUID.fromString(jwt.getSubject());
        return ResponseEntity.ok(ApiResponseDTO.ok("Step skipped",
                onboardingService.skipOptionalStep(userId, request)));
    }

    @PostMapping("/complete")
    @Operation(summary = "Validate mandatory requirements and mark onboarding completed")
    public ResponseEntity<ApiResponseDTO<OnboardingStatusResponseDTO>> complete(
            @AuthenticationPrincipal Jwt jwt
    ) {
        UUID userId = UUID.fromString(jwt.getSubject());
        return ResponseEntity.ok(ApiResponseDTO.ok("Onboarding completed",
                onboardingService.completeOnboarding(userId)));
    }
}
