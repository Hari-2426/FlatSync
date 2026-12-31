package com.flatsync.profile.responsedtos;

import com.flatsync.preference.responsedtos.DiscoveryPreferenceResponseDTO;
import com.flatsync.preference.responsedtos.LifestylePreferenceResponseDTO;
import com.flatsync.profile.enums.OnboardingStep;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProfileResponseDTO {

    private PersonalInfoResponseDTO personalInfo;
    private AddressResponseDTO address;
    private PurposeResponseDTO purposes;
    private LifestylePreferenceResponseDTO lifestylePreferences;
    private DiscoveryPreferenceResponseDTO discoveryPreferences;
    private ProfileCompletionResponseDTO completion;
    private boolean onboardingCompleted;
    private OnboardingStep onboardingStep;
    private Instant onboardingCompletedAt;
}
