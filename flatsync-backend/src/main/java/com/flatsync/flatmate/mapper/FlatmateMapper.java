package com.flatsync.flatmate.mapper;

import com.flatsync.flatmate.entity.FlatmateDiscoveryProfile;
import com.flatsync.flatmate.enums.FlatmateIntent;
import com.flatsync.flatmate.responsedtos.FlatmateDetailsResponseDTO;
import com.flatsync.flatmate.service.CompatibilityService.ComparableSnapshot;
import com.flatsync.listing.entity.FlatListing;
import com.flatsync.listing.entity.FlatListingRevision;
import com.flatsync.listing.enums.ListingStatus;
import com.flatsync.listing.enums.PricingBasis;
import com.flatsync.preference.entity.DiscoveryPreference;
import com.flatsync.preference.entity.LifestylePreference;
import com.flatsync.preference.entity.PreferredLocality;
import com.flatsync.preference.enums.CleanlinessLevel;
import com.flatsync.preference.enums.DrinkingHabit;
import com.flatsync.preference.enums.FoodPreference;
import com.flatsync.preference.enums.PetPreference;
import com.flatsync.preference.enums.RoomSharingPreference;
import com.flatsync.preference.enums.SleepSchedule;
import com.flatsync.preference.enums.SmokingHabit;
import com.flatsync.profile.entity.UserProfile;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Resolves effective public discovery attributes from:
 * - FlatmateDiscoveryProfile overrides
 * - Linked active FlatListing published revision (for HAS_FLAT)
 * - Existing UserProfile, DiscoveryPreference, and LifestylePreference
 * Strictly respects per-field show_* privacy flags.
 */
@Component
public class FlatmateMapper {

    private static final ZoneId BUSINESS_ZONE = ZoneId.of("Asia/Kolkata");

    public ResolvedProfile resolve(
            FlatmateDiscoveryProfile fdp,
            UserProfile up,
            DiscoveryPreference dp,
            LifestylePreference lp,
            FlatListing linkedListing,
            FlatListingRevision linkedRev,
            String linkedCoverUrl
    ) {
        FlatmateIntent intent = fdp != null ? fdp.getIntent() : FlatmateIntent.NEEDS_ROOM;
        boolean hasEligibleLinkedListing = intent == FlatmateIntent.HAS_FLAT
                && linkedListing != null
                && linkedListing.getStatus() == ListingStatus.ACTIVE
                && linkedRev != null;

        // Location resolution: HAS_FLAT prefers linked active property location; seekers prefer discovery preference
        String city = null;
        List<String> localities = List.of();
        if (fdp != null && fdp.getOverrideCity() != null && !fdp.getOverrideCity().isBlank()) {
            city = fdp.getOverrideCity().trim();
        } else if (hasEligibleLinkedListing && linkedRev.getLocation() != null && linkedRev.getLocation().getCity() != null) {
            city = linkedRev.getLocation().getCity().trim();
        } else if (dp != null && dp.getPreferredCity() != null && !dp.getPreferredCity().isBlank()) {
            city = dp.getPreferredCity().trim();
        }

        List<String> overrideLocs = parseLocalities(fdp != null ? fdp.getOverrideLocalities() : null);
        if (!overrideLocs.isEmpty()) {
            localities = overrideLocs;
        } else if (hasEligibleLinkedListing && linkedRev.getLocation() != null && linkedRev.getLocation().getLocality() != null) {
            localities = List.of(linkedRev.getLocation().getLocality().trim());
        } else if (dp != null && dp.getPreferredLocalities() != null && !dp.getPreferredLocalities().isEmpty()) {
            localities = dp.getPreferredLocalities().stream()
                    .map(PreferredLocality::getLocalityName)
                    .filter(s -> s != null && !s.isBlank())
                    .map(String::trim)
                    .distinct()
                    .toList();
        }

        // Budget / Rent resolution
        BigDecimal minBudget = null;
        BigDecimal maxBudget = null;
        BigDecimal monthlyRent = null;
        PricingBasis pricingBasis = null;

        if (intent == FlatmateIntent.HAS_FLAT && hasEligibleLinkedListing && linkedRev.getPricing() != null) {
            // Never expose whole-flat rent as individual budget unless basis is PER_ROOM / PER_PERSON
            PricingBasis pb = linkedRev.getPricing().getPricingBasis();
            if (pb == PricingBasis.PER_ROOM || pb == PricingBasis.PER_PERSON) {
                monthlyRent = linkedRev.getPricing().getMonthlyRent();
                pricingBasis = pb;
            } else {
                monthlyRent = fdp.getOverrideMaxBudget() != null ? fdp.getOverrideMaxBudget() : fdp.getOverrideMinBudget();
                pricingBasis = PricingBasis.PER_ROOM;
            }
        } else if (intent == FlatmateIntent.HAS_FLAT) {
            monthlyRent = (fdp != null && fdp.getOverrideMaxBudget() != null)
                    ? fdp.getOverrideMaxBudget()
                    : (fdp != null && fdp.getOverrideMinBudget() != null ? fdp.getOverrideMinBudget() : (dp != null ? dp.getMaximumBudget() : null));
            pricingBasis = PricingBasis.PER_ROOM;
        } else {
            minBudget = (fdp != null && fdp.getOverrideMinBudget() != null)
                    ? fdp.getOverrideMinBudget()
                    : (dp != null ? dp.getMinimumBudget() : null);
            maxBudget = (fdp != null && fdp.getOverrideMaxBudget() != null)
                    ? fdp.getOverrideMaxBudget()
                    : (dp != null ? dp.getMaximumBudget() : null);
        }

        // Move-in / availability
        LocalDate moveInDate = null;
        boolean flexibleMoveIn = false;
        boolean availableNow = false;
        if (hasEligibleLinkedListing) {
            availableNow = linkedRev.isAvailableImmediately()
                    || (linkedRev.getAvailableFrom() != null && !linkedRev.getAvailableFrom().isAfter(LocalDate.now(BUSINESS_ZONE)));
            moveInDate = linkedRev.getAvailableFrom();
        } else if (fdp != null && fdp.getOverrideFlexibleMove() != null) {
            flexibleMoveIn = fdp.getOverrideFlexibleMove();
            moveInDate = flexibleMoveIn ? null : fdp.getOverrideMoveInDate();
        } else if (fdp != null && fdp.getOverrideMoveInDate() != null) {
            moveInDate = fdp.getOverrideMoveInDate();
        } else if (dp != null) {
            flexibleMoveIn = dp.isFlexibleMoveIn();
            moveInDate = dp.getMoveInDate();
        }
        if (!availableNow && moveInDate != null && !moveInDate.isAfter(LocalDate.now(BUSINESS_ZONE))) {
            availableNow = true;
        }

        RoomSharingPreference roomPref = (fdp != null && fdp.getOverrideRoomPref() != null)
                ? fdp.getOverrideRoomPref()
                : (dp != null ? dp.getRoomSharingPreference() : null);

        String bio = (fdp != null && fdp.getOverrideBio() != null && !fdp.getOverrideBio().isBlank())
                ? fdp.getOverrideBio().trim()
                : (up != null ? up.getBio() : null);

        // Apply explicit per-field privacy flags for public discovery
        boolean sFood = fdp == null || fdp.isShowFoodPreference();
        boolean sSmoke = fdp == null || fdp.isShowSmoking();
        boolean sDrink = fdp == null || fdp.isShowDrinking();
        boolean sClean = fdp == null || fdp.isShowCleanliness();
        boolean sSleep = fdp == null || fdp.isShowSleepSchedule();
        boolean sPet = fdp == null || fdp.isShowPetPreference();
        boolean sGuest = fdp == null || fdp.isShowGuestFrequency();
        boolean sWork = fdp == null || fdp.isShowWorkingMode();
        boolean sPers = fdp == null || fdp.isShowPersonality();

        FoodPreference food = (lp != null && sFood) ? lp.getFoodPreference() : null;
        SmokingHabit smoking = (lp != null && sSmoke) ? lp.getSmoking() : null;
        DrinkingHabit drinking = (lp != null && sDrink) ? lp.getDrinking() : null;
        CleanlinessLevel cleanliness = (lp != null && sClean) ? lp.getCleanliness() : null;
        SleepSchedule sleep = (lp != null && sSleep) ? lp.getSleepSchedule() : null;
        PetPreference pet = (lp != null && sPet) ? lp.getPetPreference() : null;

        Map<String, String> lifestyleMap = new LinkedHashMap<>();
        if (food != null) lifestyleMap.put("foodPreference", food.name());
        if (smoking != null) lifestyleMap.put("smoking", smoking.name());
        if (drinking != null) lifestyleMap.put("drinking", drinking.name());
        if (cleanliness != null) lifestyleMap.put("cleanliness", cleanliness.name());
        if (sleep != null) lifestyleMap.put("sleepSchedule", sleep.name());
        if (pet != null) lifestyleMap.put("petPreference", pet.name());
        if (lp != null && sGuest && lp.getGuestFrequency() != null) {
            lifestyleMap.put("guestFrequency", lp.getGuestFrequency().name());
        }
        if (lp != null && sWork && lp.getWorkingMode() != null) {
            lifestyleMap.put("workingMode", lp.getWorkingMode().name());
        }
        if (lp != null && sPers && lp.getPersonality() != null) {
            lifestyleMap.put("personality", lp.getPersonality().name());
        }

        List<String> tags = buildCardTags(food, smoking, sleep, pet, cleanliness);

        FlatmateDetailsResponseDTO.LinkedListingPreviewDTO listingPreview = null;
        if (hasEligibleLinkedListing) {
            listingPreview = FlatmateDetailsResponseDTO.LinkedListingPreviewDTO.builder()
                    .listingId(linkedListing.getId())
                    .listingTitle(linkedRev.getListingTitle())
                    .listingType(linkedRev.getListingType())
                    .city(linkedRev.getLocation() != null ? linkedRev.getLocation().getCity() : null)
                    .locality(linkedRev.getLocation() != null ? linkedRev.getLocation().getLocality() : null)
                    .monthlyRent(linkedRev.getPricing() != null ? linkedRev.getPricing().getMonthlyRent() : null)
                    .pricingBasis(linkedRev.getPricing() != null ? linkedRev.getPricing().getPricingBasis() : null)
                    .coverImageUrl(linkedCoverUrl)
                    .availableImmediately(linkedRev.isAvailableImmediately())
                    .availableFrom(linkedRev.getAvailableFrom())
                    .build();
        }

        ComparableSnapshot snapshot = new ComparableSnapshot(
                intent, city, localities, minBudget, maxBudget, monthlyRent,
                moveInDate, flexibleMoveIn, availableNow,
                food, smoking, drinking, cleanliness, sleep, pet
        );

        return new ResolvedProfile(
                intent, bio, city, localities, minBudget, maxBudget, monthlyRent, pricingBasis,
                moveInDate, availableNow, flexibleMoveIn, roomPref, lifestyleMap, tags,
                listingPreview, snapshot
        );
    }

    public List<String> parseLocalities(String raw) {
        if (raw == null || raw.isBlank()) return List.of();
        return Arrays.stream(raw.split("\\|"))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .distinct()
                .toList();
    }

    public String joinLocalities(List<String> list) {
        if (list == null || list.isEmpty()) return null;
        String joined = list.stream()
                .filter(s -> s != null && !s.isBlank())
                .map(String::trim)
                .distinct()
                .collect(java.util.stream.Collectors.joining("|"));
        return joined.isEmpty() ? null : joined;
    }

    private List<String> buildCardTags(
            FoodPreference food,
            SmokingHabit smoking,
            SleepSchedule sleep,
            PetPreference pet,
            CleanlinessLevel cleanliness
    ) {
        List<String> tags = new ArrayList<>(3);
        if (food != null && food != FoodPreference.OTHER) {
            tags.add(pretty(food.name()));
        }
        if (smoking == SmokingHabit.NO) {
            tags.add("Non-smoker");
        }
        if (tags.size() < 3 && sleep != null) {
            tags.add(pretty(sleep.name()));
        }
        if (tags.size() < 3 && pet == PetPreference.PET_FRIENDLY) {
            tags.add("Pet friendly");
        }
        if (tags.size() < 3 && cleanliness == CleanlinessLevel.VERY_CLEAN) {
            tags.add("Very clean");
        }
        return tags.size() > 3 ? tags.subList(0, 3) : tags;
    }

    private String pretty(String s) {
        String lower = s.toLowerCase().replace('_', ' ');
        return Character.toUpperCase(lower.charAt(0)) + lower.substring(1);
    }

    public record ResolvedProfile(
            FlatmateIntent intent,
            String bio,
            String city,
            List<String> localities,
            BigDecimal minBudget,
            BigDecimal maxBudget,
            BigDecimal monthlyRent,
            PricingBasis pricingBasis,
            LocalDate moveInDate,
            boolean availableNow,
            boolean flexibleMoveIn,
            RoomSharingPreference roomPref,
            Map<String, String> lifestyleMap,
            List<String> cardTags,
            FlatmateDetailsResponseDTO.LinkedListingPreviewDTO linkedListing,
            ComparableSnapshot snapshot
    ) {
    }
}
