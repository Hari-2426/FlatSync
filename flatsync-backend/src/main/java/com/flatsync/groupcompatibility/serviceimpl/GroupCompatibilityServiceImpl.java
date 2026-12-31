package com.flatsync.groupcompatibility.serviceimpl;

import com.flatsync.exception.ForbiddenException;
import com.flatsync.exception.ResourceNotFoundException;
import com.flatsync.flatmate.entity.FlatmateDiscoveryProfile;
import com.flatsync.flatmate.enums.DiscoveryVisibility;
import com.flatsync.flatmate.repository.FlatmateDiscoveryProfileRepository;
import com.flatsync.flatmate.service.CompatibilityService;
import com.flatsync.groupcompatibility.calculator.GroupCompatibilityCalculator;
import com.flatsync.groupcompatibility.responsedtos.GroupCompatibilityResponseDTO;
import com.flatsync.groupcompatibility.service.GroupCompatibilityService;
import com.flatsync.household.entity.Household;
import com.flatsync.household.entity.HouseholdMember;
import com.flatsync.household.enums.HouseholdRole;
import com.flatsync.household.enums.HouseholdStatus;
import com.flatsync.household.repository.HouseholdMemberRepository;
import com.flatsync.household.repository.HouseholdRepository;
import com.flatsync.listing.entity.FlatListing;
import com.flatsync.listing.entity.FlatListingRevision;
import com.flatsync.listing.enums.ListingStatus;
import com.flatsync.listing.enums.ListingType;
import com.flatsync.listing.repository.ListingRepository;
import com.flatsync.listing.repository.ListingRevisionRepository;
import com.flatsync.moderation.repository.UserBlockRepository;
import com.flatsync.preference.entity.DiscoveryPreference;
import com.flatsync.preference.entity.LifestylePreference;
import com.flatsync.preference.repository.DiscoveryPreferenceRepository;
import com.flatsync.preference.repository.LifestylePreferenceRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class GroupCompatibilityServiceImpl implements GroupCompatibilityService {

    private final HouseholdRepository householdRepository;
    private final HouseholdMemberRepository memberRepository;
    private final LifestylePreferenceRepository lifestyleRepository;
    private final DiscoveryPreferenceRepository discoveryPrefRepository;
    private final FlatmateDiscoveryProfileRepository discoveryProfileRepository;
    private final ListingRepository listingRepository;
    private final ListingRevisionRepository listingRevisionRepository;
    private final UserBlockRepository userBlockRepository;
    private final GroupCompatibilityCalculator calculator;
    private final CompatibilityService individualCompatibilityService;

    @Override
    @Transactional(readOnly = true)
    public GroupCompatibilityResponseDTO computeForCandidate(UUID householdId, UUID candidateUserId) {
        Household household = householdRepository.findById(householdId).orElse(null);
        if (household == null || household.getStatus() != HouseholdStatus.ACTIVE) {
            return calculator.calculate(null, List.of(), 0, null);
        }
        List<HouseholdMember> active = memberRepository.findActiveByHouseholdIdWithUser(householdId);
        List<UUID> eligibleMemberIds = active.stream()
                .map(m -> m.getUser().getId())
                .filter(uid -> !uid.equals(candidateUserId))
                .filter(uid -> !userBlockRepository.isBlockedEitherDirection(candidateUserId, uid))
                .toList();

        if (eligibleMemberIds.isEmpty()) {
            return calculator.calculate(null, List.of(), 0, evaluateLocationSuitability(candidateUserId, household));
        }

        List<UUID> allPrefIds = new ArrayList<>(eligibleMemberIds);
        allPrefIds.add(candidateUserId);
        Map<UUID, LifestylePreference> prefMap = new HashMap<>();
        for (LifestylePreference lp : lifestyleRepository.findAllByUserIdIn(allPrefIds)) {
            prefMap.put(lp.getUser().getId(), lp);
        }

        LifestylePreference candidatePref = prefMap.get(candidateUserId);
        List<LifestylePreference> memberPrefs = eligibleMemberIds.stream()
                .map(prefMap::get)
                .filter(p -> p != null)
                .toList();

        return calculator.calculate(
                candidatePref,
                memberPrefs,
                eligibleMemberIds.size(),
                evaluateLocationSuitability(candidateUserId, household)
        );
    }

    @Override
    @Transactional(readOnly = true)
    public GroupCompatibilityResponseDTO computeForLinkedListing(UUID listingId, UUID viewerUserId) {
        FlatListing listing = listingRepository.findById(listingId).orElse(null);
        if (listing == null || listing.getStatus() != ListingStatus.ACTIVE || listing.getPublishedRevisionId() == null) {
            return null;
        }
        // Only show household match for shared accommodation listings (not unrelated entire-flat rentals)
        FlatListingRevision rev = listingRevisionRepository.findSummariesByIds(List.of(listing.getPublishedRevisionId()))
                .stream().findFirst().orElse(null);
        if (rev == null || rev.getListingType() == ListingType.ENTIRE_FLAT) {
            return null;
        }
        Household household = householdRepository.findByLinkedListingIdAndStatus(listingId, HouseholdStatus.ACTIVE)
                .orElse(null);
        if (household == null) {
            return null;
        }
        return computeForCandidate(household.getId(), viewerUserId);
    }

    @Override
    @Transactional(readOnly = true)
    public GroupCompatibilityResponseDTO computeForFlatmateProfile(UUID adminUserId, UUID targetProfileId) {
        HouseholdMember adminMember = memberRepository.findActiveByUserId(adminUserId)
                .filter(m -> m.getRole() == HouseholdRole.ADMIN)
                .orElseThrow(() -> new ForbiddenException("ADMIN_REQUIRED",
                        "Only a household admin can check household compatibility."));

        FlatmateDiscoveryProfile target = discoveryProfileRepository.findByIdWithUser(targetProfileId)
                .orElseThrow(() -> new ResourceNotFoundException("PROFILE_NOT_FOUND", "Flatmate profile not found."));
        UUID candidateUserId = target.getUser().getId();

        if (userBlockRepository.isBlockedEitherDirection(adminUserId, candidateUserId)) {
            throw new ForbiddenException("USER_BLOCKED", "Compatibility is unavailable for this user.");
        }
        if (target.getVisibility() != DiscoveryVisibility.VISIBLE) {
            throw new ResourceNotFoundException("PROFILE_HIDDEN", "This profile is hidden from discovery.");
        }

        GroupCompatibilityResponseDTO group = computeForCandidate(adminMember.getHousehold().getId(), candidateUserId);

        // Reuse existing individual compatibility engine for side-by-side personal score
        LifestylePreference adminLp = lifestyleRepository.findByUserId(adminUserId).orElse(null);
        LifestylePreference candLp = lifestyleRepository.findByUserId(candidateUserId).orElse(null);
        if (adminLp != null && candLp != null) {
            var personal = individualCompatibilityService.calculate(
                    toSnap(adminLp), toSnap(candLp));
            if (personal != null && personal.isSufficientData()) {
                group.setPersonalScore(personal.getScore());
            }
        }
        return group;
    }

    private CompatibilityService.ComparableSnapshot toSnap(LifestylePreference lp) {
        return new CompatibilityService.ComparableSnapshot(
                null, null, List.of(), null, null, null, null, false, false,
                lp.getFoodPreference(), lp.getSmoking(), lp.getDrinking(),
                lp.getCleanliness(), lp.getSleepSchedule(), lp.getPetPreference()
        );
    }

    private String evaluateLocationSuitability(UUID candidateUserId, Household household) {
        if (candidateUserId == null || household == null) return null;
        DiscoveryPreference dp = discoveryPrefRepository.findByUserIdWithLocalities(candidateUserId).orElse(null);
        if (dp == null || dp.getPreferredCity() == null || dp.getPreferredCity().isBlank()) return null;
        if (dp.getPreferredCity().equalsIgnoreCase(household.getCity())) {
            return "Matches your preferred city (" + household.getCity() + ").";
        }
        return "Located in " + household.getCity() + " (outside your preferred city).";
    }
}
