package com.flatsync.flatmate.serviceimpl;

import com.flatsync.exception.BadRequestException;
import com.flatsync.exception.ResourceNotFoundException;
import com.flatsync.flatmate.entity.FlatmateDiscoveryProfile;
import com.flatsync.flatmate.enums.DiscoveryVisibility;
import com.flatsync.flatmate.enums.FlatmateIntent;
import com.flatsync.flatmate.mapper.FlatmateMapper;
import com.flatsync.flatmate.repository.FlatmateDiscoveryProfileRepository;
import com.flatsync.flatmate.requestdtos.UpdateFlatmateProfileRequestDTO;
import com.flatsync.flatmate.requestdtos.UpdateVisibilityRequestDTO;
import com.flatsync.flatmate.responsedtos.FlatmateDetailsResponseDTO;
import com.flatsync.flatmate.responsedtos.FlatmateProfilePreviewResponseDTO;
import com.flatsync.flatmate.responsedtos.FlatmateProfileResponseDTO;
import com.flatsync.flatmate.service.FlatmateProfileService;
import com.flatsync.flatmate.validator.FlatmateValidator;
import com.flatsync.listing.entity.FlatListing;
import com.flatsync.listing.entity.FlatListingRevision;
import com.flatsync.listing.entity.ListingRevisionImage;
import com.flatsync.listing.enums.ListingStatus;
import com.flatsync.listing.repository.ListingRepository;
import com.flatsync.listing.repository.ListingRevisionImageRepository;
import com.flatsync.listing.repository.ListingRevisionRepository;
import com.flatsync.location.entity.City;
import com.flatsync.location.service.LocationService;
import com.flatsync.preference.entity.DiscoveryPreference;
import com.flatsync.preference.entity.LifestylePreference;
import com.flatsync.preference.repository.DiscoveryPreferenceRepository;
import com.flatsync.preference.repository.LifestylePreferenceRepository;
import com.flatsync.profile.entity.UserProfile;
import com.flatsync.profile.repository.UserProfileRepository;
import com.flatsync.user.entity.User;
import com.flatsync.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class FlatmateProfileServiceImpl implements FlatmateProfileService {

    private final FlatmateDiscoveryProfileRepository profileRepository;
    private final UserRepository userRepository;
    private final UserProfileRepository userProfileRepository;
    private final DiscoveryPreferenceRepository discoveryPreferenceRepository;
    private final LifestylePreferenceRepository lifestylePreferenceRepository;
    private final ListingRepository listingRepository;
    private final ListingRevisionRepository revisionRepository;
    private final ListingRevisionImageRepository revisionImageRepository;
    private final LocationService locationService;
    private final FlatmateMapper mapper;
    private final FlatmateValidator validator;

    @Override
    @Transactional(readOnly = true)
    public FlatmateProfileResponseDTO getMyProfile(UUID userId) {
        FlatmateDiscoveryProfile fdp = profileRepository.findByUserIdWithUser(userId).orElse(null);
        User user = fdp != null ? fdp.getUser() : userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("USER_NOT_FOUND", "User account not found."));
        return buildDTO(user, fdp);
    }

    @Override
    @Transactional(readOnly = true)
    public FlatmateProfilePreviewResponseDTO getMyPreview(UUID userId) {
        FlatmateDiscoveryProfile fdp = profileRepository.findByUserIdWithUser(userId).orElse(null);
        User user = fdp != null ? fdp.getUser() : userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("USER_NOT_FOUND", "User account not found."));

        UserProfile up = userProfileRepository.findByUserId(userId).orElse(null);
        DiscoveryPreference dp = discoveryPreferenceRepository.findByUserIdWithLocalities(userId).orElse(null);
        LifestylePreference lp = lifestylePreferenceRepository.findByUserId(userId).orElse(null);

        FlatListing linked = fdp != null ? fdp.getLinkedListing() : null;
        FlatListingRevision linkedRev = null;
        String coverUrl = null;
        if (linked != null && linked.getStatus() == ListingStatus.ACTIVE && linked.getPublishedRevisionId() != null) {
            linkedRev = revisionRepository.findFullById(linked.getPublishedRevisionId()).orElse(null);
            if (linkedRev != null) {
                List<ListingRevisionImage> revImages = revisionImageRepository.findAllByRevisionIdWithImage(linkedRev.getId());
                coverUrl = revImages.stream()
                        .filter(ListingRevisionImage::isCover)
                        .findFirst()
                        .or(() -> revImages.stream().findFirst())
                        .map(img -> "/api/v1/listings/" + linked.getId() + "/images/" + img.getImage().getId())
                        .orElse(null);
            }
        }

        FlatmateMapper.ResolvedProfile resolved = mapper.resolve(fdp, up, dp, lp, linked, linkedRev, coverUrl);
        String avatarUrl = (up != null && up.getProfileImageKey() != null && !up.getProfileImageKey().isBlank())
                ? "/api/v1/files/avatars/" + up.getProfileImageKey()
                : null;

        String primaryLocality = resolved.localities() != null && !resolved.localities().isEmpty()
                ? resolved.localities().get(0)
                : null;

        return FlatmateProfilePreviewResponseDTO.builder()
                .profileId(fdp != null ? fdp.getId() : null)
                .configured(fdp != null)
                .visibility(fdp != null ? fdp.getVisibility() : DiscoveryVisibility.HIDDEN)
                .intent(fdp != null ? fdp.getIntent() : FlatmateIntent.NEEDS_ROOM)
                .displayName(user.getFullName())
                .avatarUrl(avatarUrl)
                .emailVerified(user.isEmailVerified())
                .occupation(up != null ? up.getOccupation() : null)
                .city(resolved.city())
                .localities(resolved.localities())
                .primaryLocality(primaryLocality)
                .minBudget(resolved.minBudget())
                .maxBudget(resolved.maxBudget())
                .monthlyRent(resolved.monthlyRent())
                .moveInDate(resolved.moveInDate())
                .flexibleMoveIn(resolved.flexibleMoveIn())
                .roomPreference(resolved.roomPref())
                .bio(resolved.bio())
                .lifestyleTags(resolved.cardTags())
                .lifestylePreferences(resolved.lifestyleMap())
                .linkedListing(resolved.linkedListing())
                .build();
    }

    @Override
    @Transactional
    public FlatmateProfileResponseDTO updateMyProfile(UUID userId, UpdateFlatmateProfileRequestDTO request) {
        validator.validateProfileUpdate(request);

        User user = userRepository.findByIdForUpdate(userId)
                .orElseThrow(() -> new ResourceNotFoundException("USER_NOT_FOUND", "User account not found."));

        FlatmateDiscoveryProfile fdp = profileRepository.findByUserIdWithUser(userId)
                .orElseGet(() -> FlatmateDiscoveryProfile.builder()
                        .user(user)
                        .intent(request.getIntent())
                        .visibility(DiscoveryVisibility.HIDDEN)
                        .build());

        fdp.setIntent(request.getIntent());

        if (request.getVisibility() != null && request.getVisibility() != fdp.getVisibility()) {
            fdp.setVisibility(request.getVisibility());
            fdp.setVisibilityUpdatedAt(Instant.now());
        }

        // Validate linked listing ownership & ACTIVE status (only for HAS_FLAT)
        if (request.getIntent() == FlatmateIntent.HAS_FLAT && request.getLinkedListingId() != null) {
            FlatListing listing = listingRepository.findByIdWithOwner(request.getLinkedListingId())
                    .orElseThrow(() -> new BadRequestException("LISTING_NOT_FOUND", "Selected listing was not found."));
            if (!listing.getOwner().getId().equals(userId)) {
                throw new BadRequestException("LISTING_NOT_OWNED", "You can only link your own property listings.");
            }
            if (listing.getStatus() != ListingStatus.ACTIVE || listing.getPublishedRevisionId() == null) {
                throw new BadRequestException("LISTING_NOT_ACTIVE", "Only active published listings can be linked.");
            }
            fdp.setLinkedListing(listing);
        } else if (request.getIntent() != FlatmateIntent.HAS_FLAT) {
            fdp.setLinkedListing(null);
        } else if (request.getLinkedListingId() == null) {
            fdp.setLinkedListing(null);
        }

        fdp.setOverrideBio(trimToNull(request.getOverrideBio()));

        String rawCity = trimToNull(request.getOverrideCity());
        if (rawCity != null) {
            Optional<City> canonical = locationService.resolveExactCity(rawCity);
            fdp.setOverrideCity(canonical.map(City::getCanonicalName).orElse(rawCity));
        } else {
            fdp.setOverrideCity(null);
        }

        fdp.setOverrideLocalities(mapper.joinLocalities(request.getOverrideLocalities()));
        fdp.setOverrideMinBudget(request.getOverrideMinBudget());
        fdp.setOverrideMaxBudget(request.getOverrideMaxBudget());
        fdp.setOverrideMoveInDate(Boolean.TRUE.equals(request.getOverrideFlexibleMove()) ? null : request.getOverrideMoveInDate());
        fdp.setOverrideFlexibleMove(Boolean.TRUE.equals(request.getOverrideFlexibleMove()));
        fdp.setOverrideRoomPref(request.getOverrideRoomPref());

        if (request.getShowFoodPreference() != null) fdp.setShowFoodPreference(request.getShowFoodPreference());
        if (request.getShowSmoking() != null) fdp.setShowSmoking(request.getShowSmoking());
        if (request.getShowDrinking() != null) fdp.setShowDrinking(request.getShowDrinking());
        if (request.getShowCleanliness() != null) fdp.setShowCleanliness(request.getShowCleanliness());
        if (request.getShowSleepSchedule() != null) fdp.setShowSleepSchedule(request.getShowSleepSchedule());
        if (request.getShowPetPreference() != null) fdp.setShowPetPreference(request.getShowPetPreference());
        if (request.getShowGuestFrequency() != null) fdp.setShowGuestFrequency(request.getShowGuestFrequency());
        if (request.getShowWorkingMode() != null) fdp.setShowWorkingMode(request.getShowWorkingMode());
        if (request.getShowPersonality() != null) fdp.setShowPersonality(request.getShowPersonality());

        if (fdp.getVisibility() == DiscoveryVisibility.VISIBLE) {
            validateReadyForVisibility(user, fdp);
        }

        fdp = profileRepository.saveAndFlush(fdp);
        return buildDTO(user, fdp);
    }

    @Override
    @Transactional
    public FlatmateProfileResponseDTO updateVisibility(UUID userId, UpdateVisibilityRequestDTO request) {
        User user = userRepository.findByIdForUpdate(userId)
                .orElseThrow(() -> new ResourceNotFoundException("USER_NOT_FOUND", "User account not found."));

        FlatmateDiscoveryProfile fdp = profileRepository.findByUserIdWithUser(userId)
                .orElseGet(() -> FlatmateDiscoveryProfile.builder()
                        .user(user)
                        .intent(FlatmateIntent.NEEDS_ROOM)
                        .visibility(DiscoveryVisibility.HIDDEN)
                        .build());

        if (request.getVisibility() == DiscoveryVisibility.VISIBLE) {
            validateReadyForVisibility(user, fdp);
        }

        fdp.setVisibility(request.getVisibility());
        fdp.setVisibilityUpdatedAt(Instant.now());
        fdp = profileRepository.saveAndFlush(fdp);
        return buildDTO(user, fdp);
    }

    private void validateReadyForVisibility(User user, FlatmateDiscoveryProfile fdp) {
        UUID userId = user.getId();
        UserProfile up = userProfileRepository.findByUserId(userId).orElse(null);
        DiscoveryPreference dp = discoveryPreferenceRepository.findByUserIdWithLocalities(userId).orElse(null);
        FlatListing linked = fdp.getLinkedListing();
        FlatListingRevision linkedRev = (linked != null && linked.getStatus() == ListingStatus.ACTIVE && linked.getPublishedRevisionId() != null)
                ? revisionRepository.findFullById(linked.getPublishedRevisionId()).orElse(null)
                : null;

        FlatmateMapper.ResolvedProfile resolved = mapper.resolve(fdp, up, dp, null, linked, linkedRev, null);
        List<String> missing = new ArrayList<>();
        if (user.getFullName() == null || user.getFullName().isBlank()) {
            missing.add("display name");
        }
        if (resolved.city() == null || resolved.city().isBlank()) {
            missing.add("preferred city");
        }
        if (fdp.getIntent() == null) {
            missing.add("flatmate intention");
        }
        if (!missing.isEmpty()) {
            throw new BadRequestException(
                    "DISCOVERY_PROFILE_INCOMPLETE",
                    "Please add your " + String.join(", ", missing) + " before making your profile visible."
            );
        }
    }

    private FlatmateProfileResponseDTO buildDTO(User user, FlatmateDiscoveryProfile fdp) {
        UUID userId = user.getId();
        UserProfile up = userProfileRepository.findByUserId(userId).orElse(null);
        DiscoveryPreference dp = discoveryPreferenceRepository.findByUserIdWithLocalities(userId).orElse(null);
        LifestylePreference lp = lifestylePreferenceRepository.findByUserId(userId).orElse(null);

        FlatListing linked = fdp != null ? fdp.getLinkedListing() : null;
        FlatListingRevision linkedRev = (linked != null && linked.getStatus() == ListingStatus.ACTIVE && linked.getPublishedRevisionId() != null)
                ? revisionRepository.findFullById(linked.getPublishedRevisionId()).orElse(null)
                : null;

        FlatmateMapper.ResolvedProfile resolved = mapper.resolve(fdp, up, dp, lp, linked, linkedRev, null);

        // Fetch user's active published listings for HAS_FLAT selection dropdown
        List<FlatListing> activeOwned = listingRepository.findAllByOwnerIdAndStatusNot(userId, ListingStatus.REMOVED)
                .stream()
                .filter(l -> l.getStatus() == ListingStatus.ACTIVE && l.getPublishedRevisionId() != null)
                .toList();
        List<UUID> revIds = activeOwned.stream().map(FlatListing::getPublishedRevisionId).filter(Objects::nonNull).toList();
        Map<UUID, FlatListingRevision> revMap = new HashMap<>();
        if (!revIds.isEmpty()) {
            revisionRepository.findSummariesByIds(revIds).forEach(r -> revMap.put(r.getId(), r));
        }

        List<FlatmateProfileResponseDTO.EligibleListingOptionDTO> eligibleListings = new ArrayList<>();
        for (FlatListing l : activeOwned) {
            FlatListingRevision r = revMap.get(l.getPublishedRevisionId());
            if (r == null) continue;
            eligibleListings.add(FlatmateProfileResponseDTO.EligibleListingOptionDTO.builder()
                    .listingId(l.getId())
                    .listingTitle(r.getListingTitle())
                    .city(r.getLocation() != null ? r.getLocation().getCity() : null)
                    .locality(r.getLocation() != null ? r.getLocation().getLocality() : null)
                    .monthlyRent(r.getPricing() != null ? r.getPricing().getMonthlyRent() : null)
                    .build());
        }

        String avatarUrl = (up != null && up.getProfileImageKey() != null && !up.getProfileImageKey().isBlank())
                ? "/api/v1/files/avatars/" + up.getProfileImageKey()
                : null;

        return FlatmateProfileResponseDTO.builder()
                .profileId(fdp != null ? fdp.getId() : null)
                .intent(fdp != null ? fdp.getIntent() : FlatmateIntent.NEEDS_ROOM)
                .visibility(fdp != null ? fdp.getVisibility() : DiscoveryVisibility.HIDDEN)
                .configured(fdp != null)
                .linkedListingId(linked != null ? linked.getId() : null)
                .displayName(user.getFullName())
                .avatarUrl(avatarUrl)
                .emailVerified(user.isEmailVerified())
                .occupation(up != null ? up.getOccupation() : null)
                .overrideBio(fdp != null ? fdp.getOverrideBio() : null)
                .overrideCity(fdp != null ? fdp.getOverrideCity() : null)
                .overrideLocalities(fdp != null ? mapper.parseLocalities(fdp.getOverrideLocalities()) : List.of())
                .overrideMinBudget(fdp != null ? fdp.getOverrideMinBudget() : null)
                .overrideMaxBudget(fdp != null ? fdp.getOverrideMaxBudget() : null)
                .overrideMoveInDate(fdp != null ? fdp.getOverrideMoveInDate() : null)
                .overrideFlexibleMove(fdp != null ? fdp.getOverrideFlexibleMove() : null)
                .overrideRoomPref(fdp != null ? fdp.getOverrideRoomPref() : null)
                .effectiveBio(resolved.bio())
                .effectiveCity(resolved.city())
                .effectiveLocalities(resolved.localities())
                .effectiveMinBudget(resolved.minBudget())
                .effectiveMaxBudget(resolved.maxBudget())
                .effectiveMonthlyRent(resolved.monthlyRent())
                .effectiveMoveInDate(resolved.moveInDate())
                .effectiveFlexibleMove(resolved.flexibleMoveIn())
                .effectiveRoomPref(resolved.roomPref())
                .effectiveLifestyle(resolved.lifestyleMap())
                .showFoodPreference(fdp == null || fdp.isShowFoodPreference())
                .showSmoking(fdp == null || fdp.isShowSmoking())
                .showDrinking(fdp == null || fdp.isShowDrinking())
                .showCleanliness(fdp == null || fdp.isShowCleanliness())
                .showSleepSchedule(fdp == null || fdp.isShowSleepSchedule())
                .showPetPreference(fdp == null || fdp.isShowPetPreference())
                .showGuestFrequency(fdp == null || fdp.isShowGuestFrequency())
                .showWorkingMode(fdp == null || fdp.isShowWorkingMode())
                .showPersonality(fdp == null || fdp.isShowPersonality())
                .eligibleListings(eligibleListings)
                .visibilityUpdatedAt(fdp != null ? fdp.getVisibilityUpdatedAt() : null)
                .build();
    }

    private String trimToNull(String s) {
        if (s == null) return null;
        String t = s.trim();
        return t.isEmpty() ? null : t;
    }
}
