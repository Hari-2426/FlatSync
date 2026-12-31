package com.flatsync.profile;

import com.flatsync.exception.BadRequestException;
import com.flatsync.integration.fileupload.service.FileStorageService;
import com.flatsync.onboarding.requestdtos.SkipOnboardingStepRequestDTO;
import com.flatsync.onboarding.responsedtos.OnboardingStatusResponseDTO;
import com.flatsync.onboarding.serviceimpl.OnboardingServiceImpl;
import com.flatsync.preference.mapper.PreferenceMapper;
import com.flatsync.preference.repository.DiscoveryPreferenceRepository;
import com.flatsync.preference.repository.LifestylePreferenceRepository;
import com.flatsync.profile.entity.UserProfile;
import com.flatsync.profile.entity.UserPurpose;
import com.flatsync.profile.enums.Occupation;
import com.flatsync.profile.enums.OnboardingStep;
import com.flatsync.profile.enums.UserPurposeType;
import com.flatsync.profile.repository.UserProfileRepository;
import com.flatsync.profile.repository.UserPurposeRepository;
import com.flatsync.profile.requestdtos.UpdateAddressRequestDTO;
import com.flatsync.profile.requestdtos.UpdatePersonalInfoRequestDTO;
import com.flatsync.profile.requestdtos.UpdatePurposeRequestDTO;
import com.flatsync.profile.responsedtos.ProfileCompletionResponseDTO;
import com.flatsync.profile.serviceimpl.ProfileServiceImpl;
import com.flatsync.profile.validator.ProfileValidator;
import com.flatsync.user.entity.User;
import com.flatsync.user.enums.AccountStatus;
import com.flatsync.user.enums.Role;
import com.flatsync.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProfileAndOnboardingServiceTest {

    @Mock private UserRepository userRepository;
    @Mock private UserProfileRepository userProfileRepository;
    @Mock private UserPurposeRepository userPurposeRepository;
    @Mock private LifestylePreferenceRepository lifestyleRepository;
    @Mock private DiscoveryPreferenceRepository discoveryRepository;
    @Mock private PreferenceMapper preferenceMapper;
    @Mock private FileStorageService fileStorageService;

    private ProfileServiceImpl profileService;
    private OnboardingServiceImpl onboardingService;
    private User user;
    private UserProfile profile;

    @BeforeEach
    void setUp() {
        profileService = new ProfileServiceImpl(
                userRepository,
                userProfileRepository,
                userPurposeRepository,
                lifestyleRepository,
                discoveryRepository,
                preferenceMapper,
                new ProfileValidator(),
                fileStorageService
        );
        onboardingService = new OnboardingServiceImpl(profileService, userProfileRepository);

        user = User.builder()
                .fullName("Ananya Sharma")
                .email("ananya@flatsync.in")
                .passwordHash("hashed")
                .role(Role.USER)
                .accountStatus(AccountStatus.ACTIVE)
                .emailVerified(true)
                .build();
        user.setId(UUID.randomUUID());

        profile = UserProfile.builder()
                .user(user)
                .onboardingCompleted(false)
                .onboardingStep(OnboardingStep.PERSONAL_INFO)
                .build();
        profile.setId(UUID.randomUUID());
    }

    @Test
    void updatePersonalInfo_normalizesIndianMobileAndAdvancesStep() {
        when(userProfileRepository.findByUserIdWithUser(user.getId())).thenReturn(Optional.of(profile));
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));
        when(userProfileRepository.save(any(UserProfile.class))).thenAnswer(inv -> inv.getArgument(0));

        var res = profileService.updatePersonalInfo(user.getId(),
                UpdatePersonalInfoRequestDTO.builder()
                        .fullName("Ananya Sharma")
                        .mobileNumber("98765 43210")
                        .occupation(Occupation.WORKING_PROFESSIONAL)
                        .currentCity("Hyderabad")
                        .bio("Early riser, love coffee")
                        .build());

        assertThat(res.getMobileNumber()).isEqualTo("+919876543210");
        assertThat(res.isMobileVerified()).isFalse();
        assertThat(res.getEmail()).isEqualTo("ananya@flatsync.in");
        assertThat(profile.getOnboardingStep()).isEqualTo(OnboardingStep.PURPOSE_SELECTION);
    }

    @Test
    void updatePersonalInfo_rejectsInvalidMobileNumber() {
        when(userProfileRepository.findByUserIdWithUser(user.getId())).thenReturn(Optional.of(profile));

        assertThatThrownBy(() -> profileService.updatePersonalInfo(user.getId(),
                UpdatePersonalInfoRequestDTO.builder()
                        .fullName("Ananya Sharma")
                        .mobileNumber("12345")
                        .occupation(Occupation.STUDENT)
                        .currentCity("Hyderabad")
                        .build()))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("mobile");
    }

    @Test
    void dynamicSteps_excludesDiscoveryForListOrManageOnlyPurposes() {
        when(userProfileRepository.findByUserIdWithUser(user.getId())).thenReturn(Optional.of(profile));
        when(userPurposeRepository.findAllByUserId(user.getId()))
                .thenReturn(List.of(new UserPurpose(user.getId(), UserPurposeType.MANAGE_FLAT)));

        OnboardingStatusResponseDTO status = onboardingService.getStatus(user.getId());
        assertThat(status.isRequiresDiscoverySteps()).isFalse();
        assertThat(status.getActiveSteps()).containsExactly(
                OnboardingStep.PERSONAL_INFO,
                OnboardingStep.PURPOSE_SELECTION
        );
    }

    @Test
    void dynamicSteps_includesDiscoveryForFindFlatPurposes() {
        when(userProfileRepository.findByUserIdWithUser(user.getId())).thenReturn(Optional.of(profile));
        when(userPurposeRepository.findAllByUserId(user.getId()))
                .thenReturn(List.of(
                        new UserPurpose(user.getId(), UserPurposeType.FIND_FLAT),
                        new UserPurpose(user.getId(), UserPurposeType.FIND_FLATMATE)
                ));

        OnboardingStatusResponseDTO status = onboardingService.getStatus(user.getId());
        assertThat(status.isRequiresDiscoverySteps()).isTrue();
        assertThat(status.getActiveSteps()).containsExactly(
                OnboardingStep.PERSONAL_INFO,
                OnboardingStep.PURPOSE_SELECTION,
                OnboardingStep.LIFESTYLE_PREFERENCES,
                OnboardingStep.LOCATION_BUDGET
        );
    }

    @Test
    void skipStep_rejectsMandatorySteps() {
        when(userProfileRepository.findByUserIdWithUser(user.getId())).thenReturn(Optional.of(profile));
        when(userPurposeRepository.findAllByUserId(user.getId())).thenReturn(List.of());

        assertThatThrownBy(() -> onboardingService.skipOptionalStep(user.getId(),
                SkipOnboardingStepRequestDTO.builder().step(OnboardingStep.PERSONAL_INFO).build()))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("mandatory");
    }

    @Test
    void completeOnboarding_rejectsWhenMandatoryFieldsMissing() {
        when(userProfileRepository.findByUserIdWithUser(user.getId())).thenReturn(Optional.of(profile));
        when(userPurposeRepository.findAllByUserId(user.getId())).thenReturn(List.of());

        assertThatThrownBy(() -> onboardingService.completeOnboarding(user.getId()))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("occupation");
    }

    @Test
    void completeOnboarding_succeedsForManageOnlyWithoutDiscoverySteps() {
        profile.setOccupation(Occupation.WORKING_PROFESSIONAL);
        profile.setCurrentCity("Hyderabad");
        when(userProfileRepository.findByUserIdWithUser(user.getId())).thenReturn(Optional.of(profile));
        when(userPurposeRepository.findAllByUserId(user.getId()))
                .thenReturn(List.of(new UserPurpose(user.getId(), UserPurposeType.LIST_FLAT)));
        when(userProfileRepository.save(any(UserProfile.class))).thenAnswer(inv -> inv.getArgument(0));

        OnboardingStatusResponseDTO done = onboardingService.completeOnboarding(user.getId());
        assertThat(done.isOnboardingCompleted()).isTrue();
        assertThat(done.getOnboardingStep()).isEqualTo(OnboardingStep.COMPLETED);
        assertThat(done.getOnboardingCompletedAt()).isNotNull();
        assertThat(done.getNextRoute()).isEqualTo("/dashboard");
    }

    @Test
    void completionPercentage_normalizesOverApplicableSectionsOnly() {
        profile.setOccupation(Occupation.WORKING_PROFESSIONAL);
        profile.setCurrentCity("Hyderabad");
        profile.setBio("Calm flatmate");
        profile.setProfileImageKey("550e8400-e29b-41d4-a716-446655440000.png");

        when(userProfileRepository.findByUserIdWithUser(user.getId())).thenReturn(Optional.of(profile));
        when(userPurposeRepository.findAllByUserId(user.getId()))
                .thenReturn(List.of(new UserPurpose(user.getId(), UserPurposeType.MANAGE_FLAT)));
        when(lifestyleRepository.findByUserId(user.getId())).thenReturn(Optional.empty());
        when(discoveryRepository.findByUserIdWithLocalities(user.getId())).thenReturn(Optional.empty());

        ProfileCompletionResponseDTO comp = profileService.calculateCompletion(user.getId());
        // All 5 personal fields + purpose filled, discovery excluded -> 100%!
        assertThat(comp.getPercentage()).isEqualTo(100);
        assertThat(comp.getSectionScores()).doesNotContainKey("lifestyle");
        assertThat(comp.getSectionScores()).doesNotContainKey("discovery");
    }

    @Test
    void updatePurposes_neverModifiesUserRole() {
        when(userProfileRepository.findByUserIdWithUser(user.getId())).thenReturn(Optional.of(profile));
        when(userProfileRepository.save(any(UserProfile.class))).thenAnswer(inv -> inv.getArgument(0));

        profileService.updatePurposes(user.getId(),
                UpdatePurposeRequestDTO.builder()
                        .purposes(Set.of(UserPurposeType.FIND_FLAT, UserPurposeType.LIST_FLAT))
                        .build());

        assertThat(user.getRole()).isEqualTo(Role.USER);
    }

    @Test
    void updateAddress_persistsFieldsAndValidatesIndianPinCode() {
        when(userProfileRepository.findByUserIdWithUser(user.getId())).thenReturn(Optional.of(profile));
        when(userProfileRepository.save(any(UserProfile.class))).thenAnswer(inv -> inv.getArgument(0));

        var res = profileService.updateAddress(user.getId(),
                UpdateAddressRequestDTO.builder()
                        .addressLine1("Plot 42, Jubilee Enclave")
                        .addressLine2("Flat 3B")
                        .currentCity("Hyderabad")
                        .state("Telangana")
                        .pinCode("500081")
                        .country("India")
                        .build());

        assertThat(res.getAddressLine1()).isEqualTo("Plot 42, Jubilee Enclave");
        assertThat(res.getPinCode()).isEqualTo("500081");
        assertThat(res.getCountry()).isEqualTo("India");
        assertThat(profile.getCurrentCity()).isEqualTo("Hyderabad");

        assertThatThrownBy(() -> profileService.updateAddress(user.getId(),
                UpdateAddressRequestDTO.builder()
                        .currentCity("Hyderabad")
                        .state("Telangana")
                        .pinCode("00123")
                        .country("India")
                        .build()))
                .isInstanceOf(BadRequestException.class);
    }
}
