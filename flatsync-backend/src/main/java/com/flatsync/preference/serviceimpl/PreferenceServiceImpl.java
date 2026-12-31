package com.flatsync.preference.serviceimpl;

import com.flatsync.exception.ResourceNotFoundException;
import com.flatsync.preference.entity.DiscoveryPreference;
import com.flatsync.preference.entity.LifestylePreference;
import com.flatsync.preference.entity.PreferredLocality;
import com.flatsync.preference.mapper.PreferenceMapper;
import com.flatsync.preference.repository.DiscoveryPreferenceRepository;
import com.flatsync.preference.repository.LifestylePreferenceRepository;
import com.flatsync.preference.requestdtos.DiscoveryPreferenceRequestDTO;
import com.flatsync.preference.requestdtos.LifestylePreferenceRequestDTO;
import com.flatsync.preference.responsedtos.DiscoveryPreferenceResponseDTO;
import com.flatsync.preference.responsedtos.LifestylePreferenceResponseDTO;
import com.flatsync.preference.service.PreferenceService;
import com.flatsync.preference.validator.PreferenceValidator;
import com.flatsync.profile.entity.UserProfile;
import com.flatsync.profile.enums.OnboardingStep;
import com.flatsync.profile.service.ProfileService;
import com.flatsync.user.entity.User;
import com.flatsync.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class PreferenceServiceImpl implements PreferenceService {

    private final UserRepository userRepository;
    private final LifestylePreferenceRepository lifestyleRepository;
    private final DiscoveryPreferenceRepository discoveryRepository;
    private final ProfileService profileService;
    private final PreferenceMapper preferenceMapper;
    private final PreferenceValidator preferenceValidator;

    @Override
    @Transactional(readOnly = true)
    public LifestylePreferenceResponseDTO getLifestylePreferences(UUID userId) {
        return lifestyleRepository.findByUserId(userId)
                .map(preferenceMapper::toLifestyleDTO)
                .orElseGet(() -> LifestylePreferenceResponseDTO.builder().build());
    }

    @Override
    @Transactional
    public LifestylePreferenceResponseDTO updateLifestylePreferences(UUID userId, LifestylePreferenceRequestDTO request) {
        User user = getUserOrThrow(userId);
        LifestylePreference entity = lifestyleRepository.findByUserId(userId)
                .orElseGet(() -> LifestylePreference.builder().user(user).build());

        entity.setFoodPreference(request.getFoodPreference());
        entity.setSmoking(request.getSmoking());
        entity.setDrinking(request.getDrinking());
        entity.setSleepSchedule(request.getSleepSchedule());
        entity.setCleanliness(request.getCleanliness());
        entity.setPetPreference(request.getPetPreference());
        entity.setGuestFrequency(request.getGuestFrequency());
        entity.setWorkingMode(request.getWorkingMode());
        entity.setPersonality(request.getPersonality());

        LifestylePreference saved = lifestyleRepository.save(entity);

        UserProfile profile = profileService.getOrCreateProfile(userId);
        if (!profile.isOnboardingCompleted()
                && profile.getOnboardingStep() == OnboardingStep.LIFESTYLE_PREFERENCES) {
            profile.setOnboardingStep(OnboardingStep.LOCATION_BUDGET);
        }

        return preferenceMapper.toLifestyleDTO(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public DiscoveryPreferenceResponseDTO getDiscoveryPreferences(UUID userId) {
        return discoveryRepository.findByUserIdWithLocalities(userId)
                .map(preferenceMapper::toDiscoveryDTO)
                .orElseGet(() -> DiscoveryPreferenceResponseDTO.builder()
                        .preferredLocalities(List.of())
                        .flexibleMoveIn(false)
                        .build());
    }

    @Override
    @Transactional
    public DiscoveryPreferenceResponseDTO updateDiscoveryPreferences(UUID userId, DiscoveryPreferenceRequestDTO request) {
        User user = getUserOrThrow(userId);
        DiscoveryPreference entity = discoveryRepository.findByUserIdWithLocalities(userId)
                .orElseGet(() -> DiscoveryPreference.builder().user(user).build());

        preferenceValidator.validateDiscoveryRequest(request, entity.getMoveInDate());

        String preferredCity = request.getPreferredCity() == null ? null : request.getPreferredCity().trim();
        entity.setPreferredCity(preferredCity != null && preferredCity.isEmpty() ? null : preferredCity);
        entity.setMinimumBudget(request.getMinimumBudget());
        entity.setMaximumBudget(request.getMaximumBudget());
        entity.setFlexibleMoveIn(request.isFlexibleMoveIn());
        entity.setMoveInDate(request.isFlexibleMoveIn() ? null : request.getMoveInDate());
        entity.setRoomSharingPreference(request.getRoomSharingPreference());
        entity.setFurnishingPreference(request.getFurnishingPreference());

        // Deduplicate & replace preferred localities cleanly (flush deletes before inserts
        // so PostgreSQL UNIQUE(discovery_preference_id, locality_name) never conflicts)
        List<String> uniqueLocalities = preferenceValidator.deduplicateLocalities(request.getPreferredLocalities());
        entity.getPreferredLocalities().clear();
        if (entity.getId() != null) {
            discoveryRepository.flush();
        }
        for (String name : uniqueLocalities) {
            entity.getPreferredLocalities().add(
                    PreferredLocality.builder()
                            .discoveryPreference(entity)
                            .localityName(name)
                            .build()
            );
        }

        DiscoveryPreference saved = discoveryRepository.save(entity);
        return preferenceMapper.toDiscoveryDTO(saved);
    }

    private User getUserOrThrow(UUID userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("USER_NOT_FOUND", "User account not found."));
    }
}
