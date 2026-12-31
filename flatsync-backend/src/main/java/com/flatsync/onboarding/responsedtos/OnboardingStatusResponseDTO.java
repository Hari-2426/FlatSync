package com.flatsync.onboarding.responsedtos;

import com.flatsync.profile.enums.OnboardingStep;
import com.flatsync.profile.enums.UserPurposeType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.List;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OnboardingStatusResponseDTO {

    private boolean onboardingCompleted;
    private OnboardingStep onboardingStep;
    private Instant onboardingCompletedAt;
    private List<UserPurposeType> selectedPurposes;
    private boolean requiresDiscoverySteps;
    private List<OnboardingStep> activeSteps;
    private String nextRoute;
}
