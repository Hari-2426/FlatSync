package com.flatsync.onboarding.service;

import com.flatsync.onboarding.requestdtos.SkipOnboardingStepRequestDTO;
import com.flatsync.onboarding.responsedtos.OnboardingStatusResponseDTO;

import java.util.UUID;

public interface OnboardingService {

    OnboardingStatusResponseDTO getStatus(UUID userId);

    OnboardingStatusResponseDTO skipOptionalStep(UUID userId, SkipOnboardingStepRequestDTO request);

    OnboardingStatusResponseDTO completeOnboarding(UUID userId);
}
