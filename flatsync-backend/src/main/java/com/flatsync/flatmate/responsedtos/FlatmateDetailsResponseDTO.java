package com.flatsync.flatmate.responsedtos;

import com.flatsync.connection.enums.ConnectionStatus;
import com.flatsync.flatmate.enums.FlatmateIntent;
import com.flatsync.listing.enums.ListingType;
import com.flatsync.listing.enums.PricingBasis;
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
public class FlatmateDetailsResponseDTO {
    private UUID profileId;
    private String displayName;
    private String avatarUrl;
    private boolean emailVerified;
    private Occupation occupation;
    private String bio;
    private FlatmateIntent intent;
    private String city;
    private String primaryLocality;
    private List<String> localities;
    private BigDecimal minBudget;
    private BigDecimal maxBudget;
    private BigDecimal monthlyRent;
    private PricingBasis pricingBasis;
    private LocalDate moveInDate;
    private boolean availableNow;
    private boolean flexibleMoveIn;
    private RoomSharingPreference roomPreference;
    private Map<String, String> lifestylePreferences; // Only explicitly shared fields!
    private LinkedListingPreviewDTO linkedListing;
    private CompatibilityResponseDTO compatibility;
    private boolean saved;
    private ConnectionStatus connectionStatus;
    private UUID connectionRequestId;
    private boolean incomingRequest;
    private Instant memberSince;

    @Getter
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class LinkedListingPreviewDTO {
        private UUID listingId;
        private String listingTitle;
        private ListingType listingType;
        private String city;
        private String locality;
        private BigDecimal monthlyRent;
        private PricingBasis pricingBasis;
        private String coverImageUrl;
        private boolean availableImmediately;
        private LocalDate availableFrom;
    }
}
