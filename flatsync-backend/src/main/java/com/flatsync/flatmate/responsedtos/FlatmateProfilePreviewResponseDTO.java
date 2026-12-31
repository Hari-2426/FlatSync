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
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Approved read-only self-preview of how a user's flatmate discovery profile
 * appears to other eligible FlatSync members.
 * Excludes private contact details, exact DOB/address, and self-compatibility.
 */
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FlatmateProfilePreviewResponseDTO {
    private UUID profileId;
    private boolean configured;
    private DiscoveryVisibility visibility;
    private FlatmateIntent intent;
    private String displayName;
    private String avatarUrl;
    private boolean emailVerified;
    private Occupation occupation;
    private String city;
    private List<String> localities;
    private String primaryLocality;
    private BigDecimal minBudget;
    private BigDecimal maxBudget;
    private BigDecimal monthlyRent;
    private LocalDate moveInDate;
    private boolean flexibleMoveIn;
    private RoomSharingPreference roomPreference;
    private String bio;
    private List<String> lifestyleTags;
    private Map<String, String> lifestylePreferences;
    private FlatmateDetailsResponseDTO.LinkedListingPreviewDTO linkedListing;
}
