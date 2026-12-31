package com.flatsync.onboarding.serviceimpl;

import com.flatsync.exception.BadRequestException;
import com.flatsync.onboarding.requestdtos.SkipOnboardingStepRequestDTO;
import com.flatsync.onboarding.responsedtos.OnboardingStatusResponseDTO;
import com.flatsync.onboarding.service.OnboardingService;
import com.flatsync.profile.entity.UserProfile;
import com.flatsync.profile.enums.OnboardingStep;
import com.flatsync.profile.enums.UserPurposeType;
import com.flatsync.profile.repository.UserProfileRepository;
import com.flatsync.profile.service.ProfileService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class OnboardingServiceImpl implements OnboardingService {

    private final ProfileService profileService;
    private final UserProfileRepository userProfileRepository;

    @Override
    @Transactional
    public OnboardingStatusResponseDTO getStatus(UUID userId) {
        UserProfile profile = profileService.getOrCreateProfile(userId);
        List<UserPurposeType> purposes = profileService.getPurposeList(userId);
        return buildStatus(profile, purposes);
    }

    @Override
    @Transactional
    public OnboardingStatusResponseDTO skipOptionalStep(UUID userId, SkipOnboardingStepRequestDTO request) {
        UserProfile profile = profileService.getOrCreateProfile(userId);
        List<UserPurposeType> purposes = profileService.getPurposeList(userId);

        if (request.getStep() == OnboardingStep.PERSONAL_INFO
                || request.getStep() == OnboardingStep.PURPOSE_SELECTION) {
            throw new BadRequestException("STEP_NOT_SKIPPABLE",
                    "Personal information and purpose selection are mandatory steps.");
        }

        // Preserve any previously saved preferences — only advance pointer
        if (!profile.isOnboardingCompleted() && request.getStep() == OnboardingStep.LIFESTYLE_PREFERENCES) {
            profile.setOnboardingStep(OnboardingStep.LOCATION_BUDGET);
            userProfileRepository.save(profile);
        }

        return buildStatus(profile, purposes);
    }

    @Override
    @Transactional
    public OnboardingStatusResponseDTO completeOnboarding(UUID userId) {
        UserProfile profile = profileService.getOrCreateProfile(userId);
        List<UserPurposeType> purposes = profileService.getPurposeList(userId);

        if (profile.isOnboardingCompleted()) {
            return buildStatus(profile, purposes);
        }

        // Server-side validation of mandatory steps
        if (profile.getUser().getFullName() == null || profile.getUser().getFullName().isBlank()) {
            throw new BadRequestException("ONBOARDING_INCOMPLETE", "Please provide your full name first.");
        }
        if (profile.getOccupation() == null) {
            throw new BadRequestException("ONBOARDING_INCOMPLETE", "Please select your occupation.");
        }
        if (profile.getCurrentCity() == null || profile.getCurrentCity().isBlank()) {
            throw new BadRequestException("ONBOARDING_INCOMPLETE", "Please enter your current city.");
        }
        if (purposes.isEmpty()) {
            throw new BadRequestException("ONBOARDING_INCOMPLETE",
                    "Please select at least one purpose before completing setup.");
        }

        profile.setOnboardingCompleted(true);
        profile.setOnboardingStep(OnboardingStep.COMPLETED);
        profile.setOnboardingCompletedAt(Instant.now());
        userProfileRepository.save(profile);

        return buildStatus(profile, purposes);
    }

    private OnboardingStatusResponseDTO buildStatus(UserProfile profile, List<UserPurposeType> purposes) {
        boolean requiresDiscovery = purposes.stream().anyMatch(UserPurposeType::requiresDiscoverySteps);

        List<OnboardingStep> activeSteps = new ArrayList<>();
        activeSteps.add(OnboardingStep.PERSONAL_INFO);
        activeSteps.add(OnboardingStep.PURPOSE_SELECTION);
        if (requiresDiscovery) {
            activeSteps.add(OnboardingStep.LIFESTYLE_PREFERENCES);
            activeSteps.add(OnboardingStep.LOCATION_BUDGET);
        }

        return OnboardingStatusResponseDTO.builder()
                .onboardingCompleted(profile.isOnboardingCompleted())
                .onboardingStep(profile.getOnboardingStep())
                .onboardingCompletedAt(profile.getOnboardingCompletedAt())
                .selectedPurposes(purposes)
                .requiresDiscoverySteps(requiresDiscovery)
                .activeSteps(activeSteps)
                .nextRoute(profile.isOnboardingCompleted() ? "/dashboard" : "/onboarding")
                .build();
    }
}
