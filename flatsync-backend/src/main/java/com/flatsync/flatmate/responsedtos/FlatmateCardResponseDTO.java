package com.flatsync.flatmate.responsedtos;

import com.flatsync.connection.enums.ConnectionStatus;
import com.flatsync.flatmate.enums.FlatmateIntent;
import com.flatsync.listing.enums.PricingBasis;
import com.flatsync.preference.enums.RoomSharingPreference;
import com.flatsync.profile.enums.Occupation;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * Privacy-safe flatmate discovery card DTO.
 * NEVER exposes email, mobile number, date of birth, exact residential address, or password hashes.
 */
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FlatmateCardResponseDTO {
    private UUID profileId;
    private String displayName;
    private String avatarUrl;
    private boolean emailVerified;
    private Occupation occupation;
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
    private List<String> lifestyleTags;
    private Integer compatibilityScore;
    private int comparedFactors;
    private boolean saved;
    private ConnectionStatus connectionStatus;
    private UUID connectionRequestId;
    private boolean incomingRequest;
}
