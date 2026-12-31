package com.flatsync.flatmate.responsedtos;

import com.flatsync.flatmate.enums.DiscoveryVisibility;
import com.flatsync.flatmate.enums.FlatmateIntent;
import com.flatsync.preference.enums.RoomSharingPreference;
import com.flatsync.profile.enums.Occupation;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FlatmateProfileResponseDTO {
    private UUID profileId;
    private FlatmateIntent intent;
    private DiscoveryVisibility visibility;
    private boolean configured;
    private UUID linkedListingId;
    private String displayName;
    private String avatarUrl;
    private boolean emailVerified;
    private Occupation occupation;

    // Raw override fields (editable in My Visibility modal)
    private String overrideBio;
    private String overrideCity;
    private List<String> overrideLocalities;
    private BigDecimal overrideMinBudget;
    private BigDecimal overrideMaxBudget;
    private LocalDate overrideMoveInDate;
    private Boolean overrideFlexibleMove;
    private RoomSharingPreference overrideRoomPref;

    // Effective resolved preview (what other users actually see when VISIBLE)
    private String effectiveBio;
    private String effectiveCity;
    private List<String> effectiveLocalities;
    private BigDecimal effectiveMinBudget;
    private BigDecimal effectiveMaxBudget;
    private BigDecimal effectiveMonthlyRent;
    private LocalDate effectiveMoveInDate;
    private boolean effectiveFlexibleMove;
    private RoomSharingPreference effectiveRoomPref;
    private Map<String, String> effectiveLifestyle;

    // Per-field sharing flags
    private boolean showFoodPreference;
    private boolean showSmoking;
    private boolean showDrinking;
    private boolean showCleanliness;
    private boolean showSleepSchedule;
    private boolean showPetPreference;
    private boolean showGuestFrequency;
    private boolean showWorkingMode;
    private boolean showPersonality;

    private List<EligibleListingOptionDTO> eligibleListings;
    private Instant visibilityUpdatedAt;

    @Getter
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class EligibleListingOptionDTO {
        private UUID listingId;
        private String listingTitle;
        private String city;
        private String locality;
        private BigDecimal monthlyRent;
    }
}
