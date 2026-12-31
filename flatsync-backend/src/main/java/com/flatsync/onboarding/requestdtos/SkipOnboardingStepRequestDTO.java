package com.flatsync.onboarding.requestdtos;

import com.flatsync.profile.enums.OnboardingStep;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SkipOnboardingStepRequestDTO {

    @NotNull(message = "Step is required.")
    private OnboardingStep step;
}
