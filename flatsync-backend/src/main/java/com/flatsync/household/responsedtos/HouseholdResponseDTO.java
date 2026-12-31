package com.flatsync.household.responsedtos;

import com.flatsync.household.enums.HouseholdRole;
import com.flatsync.household.enums.HouseholdStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class HouseholdResponseDTO {

    private UUID id;
    private String name;
    private String city;
    private String locality;
    private String propertyType;
    private String bhkConfiguration;
    private String furnishingStatus;
    private int maximumMembers;
    private int activeMembers;
    private int availableSpaces;
    private String description;
    private HouseholdStatus status;
    private HouseholdRole myRole;
    private long pendingJoinRequestsCount;
    private LinkedListingDTO linkedListing;
    private boolean allowListingApplications;
    private List<HouseholdMemberResponseDTO> members;
    private List<HouseholdRuleResponseDTO> rules;
    private AdminTransferResponseDTO pendingAdminTransfer;
    private Instant createdAt;
    private Instant updatedAt;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class LinkedListingDTO {
        private UUID listingId;
        private String listingTitle;
        private String listingType;
        private String city;
        private String locality;
        private BigDecimal monthlyRent;
        private String pricingBasis;
        private String status;
        private String coverImageUrl;
    }
}
