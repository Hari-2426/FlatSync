package com.flatsync.profile.serviceimpl;

import com.flatsync.exception.ResourceNotFoundException;
import com.flatsync.integration.fileupload.responsedtos.StoredFileDTO;
import com.flatsync.integration.fileupload.service.FileStorageService;
import com.flatsync.preference.entity.DiscoveryPreference;
import com.flatsync.preference.entity.LifestylePreference;
import com.flatsync.preference.mapper.PreferenceMapper;
import com.flatsync.preference.repository.DiscoveryPreferenceRepository;
import com.flatsync.preference.repository.LifestylePreferenceRepository;
import com.flatsync.preference.responsedtos.DiscoveryPreferenceResponseDTO;
import com.flatsync.preference.responsedtos.LifestylePreferenceResponseDTO;
import com.flatsync.profile.entity.UserProfile;
import com.flatsync.profile.entity.UserPurpose;
import com.flatsync.profile.enums.OnboardingStep;
import com.flatsync.profile.enums.UserPurposeType;
import com.flatsync.profile.repository.UserProfileRepository;
import com.flatsync.profile.repository.UserPurposeRepository;
import com.flatsync.profile.requestdtos.UpdateAddressRequestDTO;
import com.flatsync.profile.requestdtos.UpdatePersonalInfoRequestDTO;
import com.flatsync.profile.requestdtos.UpdatePurposeRequestDTO;
import com.flatsync.profile.responsedtos.AddressResponseDTO;
import com.flatsync.profile.responsedtos.PersonalInfoResponseDTO;
import com.flatsync.profile.responsedtos.ProfileCompletionResponseDTO;
import com.flatsync.profile.responsedtos.ProfilePictureResponseDTO;
import com.flatsync.profile.responsedtos.ProfileResponseDTO;
import com.flatsync.profile.responsedtos.PurposeResponseDTO;
import com.flatsync.profile.service.ProfileService;
import com.flatsync.profile.validator.ProfileValidator;
import com.flatsync.user.entity.User;
import com.flatsync.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class ProfileServiceImpl implements ProfileService {

    private static final String AVATAR_URL_PREFIX = "/api/v1/files/avatars/";

    private final UserRepository userRepository;
    private final UserProfileRepository userProfileRepository;
    private final UserPurposeRepository userPurposeRepository;
    private final LifestylePreferenceRepository lifestylePreferenceRepository;
    private final DiscoveryPreferenceRepository discoveryPreferenceRepository;
    private final PreferenceMapper preferenceMapper;
    private final ProfileValidator profileValidator;
    private final FileStorageService fileStorageService;

    @Override
    @Transactional
    public UserProfile getOrCreateProfile(UUID userId) {
        return userProfileRepository.findByUserIdWithUser(userId)
                .orElseGet(() -> createProfileSafely(userId));
    }

    private UserProfile createProfileSafely(UUID userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("USER_NOT_FOUND", "User account not found."));
        try {
            UserProfile profile = UserProfile.builder()
                    .user(user)
                    .onboardingCompleted(false)
                    .onboardingStep(OnboardingStep.PERSONAL_INFO)
                    .build();
            return userProfileRepository.saveAndFlush(profile);
        } catch (DataIntegrityViolationException ex) {
            // Concurrent creation — return the winning row cleanly
            return userProfileRepository.findByUserIdWithUser(userId)
                    .orElseThrow(() -> new ResourceNotFoundException("PROFILE_NOT_FOUND", "Profile not found."));
        }
    }

    @Override
    @Transactional
    public ProfileResponseDTO getMyProfile(UUID userId) {
        UserProfile profile = getOrCreateProfile(userId);
        List<UserPurposeType> purposes = getPurposeList(userId);
        boolean requiresDiscovery = purposes.stream().anyMatch(UserPurposeType::requiresDiscoverySteps);

        LifestylePreferenceResponseDTO lifestyle = lifestylePreferenceRepository.findByUserId(userId)
                .map(preferenceMapper::toLifestyleDTO)
                .orElse(null);

        DiscoveryPreferenceResponseDTO discovery = discoveryPreferenceRepository.findByUserIdWithLocalities(userId)
                .map(preferenceMapper::toDiscoveryDTO)
                .orElse(null);

        ProfileCompletionResponseDTO completion = computeCompletion(
                profile, purposes, lifestyle, discovery, requiresDiscovery);

        return ProfileResponseDTO.builder()
                .personalInfo(toPersonalInfoDTO(profile.getUser(), profile))
                .address(toAddressDTO(profile))
                .purposes(PurposeResponseDTO.builder()
                        .purposes(purposes)
                        .requiresDiscoverySteps(requiresDiscovery)
                        .build())
                .lifestylePreferences(lifestyle)
                .discoveryPreferences(discovery)
                .completion(completion)
                .onboardingCompleted(profile.isOnboardingCompleted())
                .onboardingStep(profile.getOnboardingStep())
                .onboardingCompletedAt(profile.getOnboardingCompletedAt())
                .build();
    }

    @Override
    @Transactional
    public PersonalInfoResponseDTO updatePersonalInfo(UUID userId, UpdatePersonalInfoRequestDTO request) {
        UserProfile profile = getOrCreateProfile(userId);
        User user = profile.getUser();

        String normalizedName = profileValidator.normalizeText(request.getFullName());
        String normalizedMobile = profileValidator.normalizeAndValidateMobile(request.getMobileNumber());
        String normalizedCity = profileValidator.normalizeText(request.getCurrentCity());
        String normalizedBio = profileValidator.normalizeText(request.getBio());

        user.setFullName(normalizedName);
        userRepository.save(user);

        profile.setMobileNumber(normalizedMobile);
        profile.setDateOfBirth(request.getDateOfBirth());
        profile.setGender(request.getGender());
        profile.setOccupation(request.getOccupation());
        profile.setCurrentCity(normalizedCity);
        profile.setBio(normalizedBio);

        // Advance onboarding step if still on step 1
        if (!profile.isOnboardingCompleted() && profile.getOnboardingStep() == OnboardingStep.PERSONAL_INFO) {
            profile.setOnboardingStep(OnboardingStep.PURPOSE_SELECTION);
        }

        userProfileRepository.save(profile);
        return toPersonalInfoDTO(user, profile);
    }

    @Override
    @Transactional
    public AddressResponseDTO updateAddress(UUID userId, UpdateAddressRequestDTO request) {
        UserProfile profile = getOrCreateProfile(userId);

        String normalizedCity = profileValidator.normalizeText(request.getCurrentCity());
        String normalizedCountry = profileValidator.normalizeText(request.getCountry());
        String normalizedPin = profileValidator.normalizeAndValidatePinCode(request.getPinCode(), normalizedCountry);

        profile.setAddressLine1(profileValidator.normalizeText(request.getAddressLine1()));
        profile.setAddressLine2(profileValidator.normalizeText(request.getAddressLine2()));
        profile.setCurrentCity(normalizedCity);
        profile.setState(profileValidator.normalizeText(request.getState()));
        profile.setPinCode(normalizedPin);
        profile.setCountry(normalizedCountry);

        userProfileRepository.save(profile);
        return toAddressDTO(profile);
    }

    private AddressResponseDTO toAddressDTO(UserProfile profile) {
        return AddressResponseDTO.builder()
                .addressLine1(profile.getAddressLine1())
                .addressLine2(profile.getAddressLine2())
                .currentCity(profile.getCurrentCity())
                .state(profile.getState())
                .pinCode(profile.getPinCode())
                .country(profile.getCountry())
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public PurposeResponseDTO getPurposes(UUID userId) {
        List<UserPurposeType> purposes = getPurposeList(userId);
        return PurposeResponseDTO.builder()
                .purposes(purposes)
                .requiresDiscoverySteps(purposes.stream().anyMatch(UserPurposeType::requiresDiscoverySteps))
                .build();
    }

    @Override
    @Transactional
    public PurposeResponseDTO updatePurposes(UUID userId, UpdatePurposeRequestDTO request) {
        UserProfile profile = getOrCreateProfile(userId);

        userPurposeRepository.deleteAllByUserId(userId);
        userPurposeRepository.flush();

        List<UserPurpose> entities = request.getPurposes().stream()
                .map(purpose -> new UserPurpose(userId, purpose))
                .toList();
        userPurposeRepository.saveAll(entities);

        List<UserPurposeType> savedPurposes = new ArrayList<>(request.getPurposes());
        boolean requiresDiscovery = savedPurposes.stream().anyMatch(UserPurposeType::requiresDiscoverySteps);

        if (!profile.isOnboardingCompleted()) {
            if (requiresDiscovery) {
                if (profile.getOnboardingStep() == OnboardingStep.PERSONAL_INFO
                        || profile.getOnboardingStep() == OnboardingStep.PURPOSE_SELECTION) {
                    profile.setOnboardingStep(OnboardingStep.LIFESTYLE_PREFERENCES);
                }
            } else {
                profile.setOnboardingStep(OnboardingStep.PURPOSE_SELECTION);
            }
            userProfileRepository.save(profile);
        }

        return PurposeResponseDTO.builder()
                .purposes(savedPurposes)
                .requiresDiscoverySteps(requiresDiscovery)
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public List<UserPurposeType> getPurposeList(UUID userId) {
        return userPurposeRepository.findAllByUserId(userId).stream()
                .map(UserPurpose::getPurpose)
                .toList();
    }

    @Override
    @Transactional
    public ProfilePictureResponseDTO uploadProfilePicture(UUID userId, MultipartFile file) {
        UserProfile profile = getOrCreateProfile(userId);
        String oldKey = profile.getProfileImageKey();

        // Store new file first so any upload error preserves the previous avatar intact
        StoredFileDTO stored = fileStorageService.storeAvatar(file);
        profile.setProfileImageKey(stored.getFileKey());
        userProfileRepository.save(profile);

        if (oldKey != null && !oldKey.equals(stored.getFileKey())) {
            fileStorageService.deleteAvatar(oldKey);
        }

        return ProfilePictureResponseDTO.builder()
                .profileImageUrl(AVATAR_URL_PREFIX + stored.getFileKey())
                .build();
    }

    @Override
    @Transactional
    public void deleteProfilePicture(UUID userId) {
        UserProfile profile = getOrCreateProfile(userId);
        String oldKey = profile.getProfileImageKey();
        if (oldKey != null) {
            profile.setProfileImageKey(null);
            userProfileRepository.save(profile);
            fileStorageService.deleteAvatar(oldKey);
        }
    }

    @Override
    @Transactional
    public ProfileCompletionResponseDTO calculateCompletion(UUID userId) {
        UserProfile profile = getOrCreateProfile(userId);
        List<UserPurposeType> purposes = getPurposeList(userId);
        boolean requiresDiscovery = purposes.stream().anyMatch(UserPurposeType::requiresDiscoverySteps);

        LifestylePreferenceResponseDTO lifestyle = lifestylePreferenceRepository.findByUserId(userId)
                .map(preferenceMapper::toLifestyleDTO)
                .orElse(null);
        DiscoveryPreferenceResponseDTO discovery = discoveryPreferenceRepository.findByUserIdWithLocalities(userId)
                .map(preferenceMapper::toDiscoveryDTO)
                .orElse(null);

        return computeCompletion(profile, purposes, lifestyle, discovery, requiresDiscovery);
    }

    private ProfileCompletionResponseDTO computeCompletion(
            UserProfile profile,
            List<UserPurposeType> purposes,
            LifestylePreferenceResponseDTO lifestyle,
            DiscoveryPreferenceResponseDTO discovery,
            boolean requiresDiscovery
    ) {
        List<String> suggestions = new ArrayList<>();

        // Section 1: Personal Info (base weight 40%) — excludes sensitive optional fields (DOB, gender)
        int personalFilled = 0;
        int personalTotal = 5;
        if (hasText(profile.getUser().getFullName())) personalFilled++;
        else suggestions.add("Add your full name");

        if (profile.getOccupation() != null) personalFilled++;
        else suggestions.add("Select your occupation");

        if (hasText(profile.getCurrentCity())) personalFilled++;
        else suggestions.add("Add your current city");

        if (hasText(profile.getBio())) personalFilled++;
        else suggestions.add("Write a short bio");

        if (hasText(profile.getProfileImageKey())) personalFilled++;
        else suggestions.add("Upload a profile picture");

        double personalRatio = (double) personalFilled / personalTotal;

        // Section 2: Purpose Selection (base weight 20%)
        double purposeRatio = purposes.isEmpty() ? 0.0 : 1.0;
        if (purposes.isEmpty()) {
            suggestions.add("Choose what brings you to FlatSync");
        }

        // Normalize applicable weights to 100%
        double weightPersonal = 40.0;
        double weightPurpose = 20.0;
        double weightLifestyle = requiresDiscovery ? 20.0 : 0.0;
        double weightDiscovery = requiresDiscovery ? 20.0 : 0.0;
        double totalWeight = weightPersonal + weightPurpose + weightLifestyle + weightDiscovery;

        double lifestyleRatio = 0.0;
        if (requiresDiscovery) {
            int filled = 0;
            int total = 9;
            if (lifestyle != null) {
                if (lifestyle.getFoodPreference() != null) filled++;
                if (lifestyle.getSmoking() != null) filled++;
                if (lifestyle.getDrinking() != null) filled++;
                if (lifestyle.getSleepSchedule() != null) filled++;
                if (lifestyle.getCleanliness() != null) filled++;
                if (lifestyle.getPetPreference() != null) filled++;
                if (lifestyle.getGuestFrequency() != null) filled++;
                if (lifestyle.getWorkingMode() != null) filled++;
                if (lifestyle.getPersonality() != null) filled++;
            }
            lifestyleRatio = (double) filled / total;
            if (filled == 0) suggestions.add("Share your lifestyle preferences");
        }

        double discoveryRatio = 0.0;
        if (requiresDiscovery) {
            int filled = 0;
            int total = 5;
            if (discovery != null) {
                if (hasText(discovery.getPreferredCity())) filled++;
                if (discovery.getPreferredLocalities() != null && !discovery.getPreferredLocalities().isEmpty()) filled++;
                if (discovery.getMinimumBudget() != null || discovery.getMaximumBudget() != null) filled++;
                if (discovery.getRoomSharingPreference() != null) filled++;
                if (discovery.getFurnishingPreference() != null) filled++;
            }
            discoveryRatio = (double) filled / total;
            if (filled == 0) suggestions.add("Set your preferred location and budget");
        }

        double weightedSum = personalRatio * weightPersonal
                + purposeRatio * weightPurpose
                + lifestyleRatio * weightLifestyle
                + discoveryRatio * weightDiscovery;

        int overallPercentage = (int) Math.round((weightedSum / totalWeight) * 100.0);

        Map<String, Integer> sectionScores = new LinkedHashMap<>();
        sectionScores.put("personalInfo", (int) Math.round(personalRatio * 100));
        sectionScores.put("purposes", (int) Math.round(purposeRatio * 100));
        if (requiresDiscovery) {
            sectionScores.put("lifestyle", (int) Math.round(lifestyleRatio * 100));
            sectionScores.put("discovery", (int) Math.round(discoveryRatio * 100));
        }

        return ProfileCompletionResponseDTO.builder()
                .percentage(Math.min(100, Math.max(0, overallPercentage)))
                .sectionScores(sectionScores)
                .suggestions(suggestions)
                .build();
    }

    private PersonalInfoResponseDTO toPersonalInfoDTO(User user, UserProfile profile) {
        String imageUrl = hasText(profile.getProfileImageKey())
                ? AVATAR_URL_PREFIX + profile.getProfileImageKey()
                : null;

        return PersonalInfoResponseDTO.builder()
                .fullName(user.getFullName())
                .email(user.getEmail())
                .emailVerified(user.isEmailVerified())
                .profileImageUrl(imageUrl)
                .mobileNumber(profile.getMobileNumber())
                .mobileVerified(false) // Never auto-verify mobile numbers
                .dateOfBirth(profile.getDateOfBirth())
                .gender(profile.getGender())
                .occupation(profile.getOccupation())
                .currentCity(profile.getCurrentCity())
                .bio(profile.getBio())
                .build();
    }

    private boolean hasText(String value) {
        return value != null && !value.isBlank();
    }
}
