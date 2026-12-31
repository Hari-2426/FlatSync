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
public class HouseholdSummaryResponseDTO {

    private UUID id;
    private String name;
    private String city;
    private String locality;
    private String bhkConfiguration;
    private int activeMembers;
    private int maximumMembers;
    private int availableSpaces;
    private HouseholdStatus status;
    private HouseholdRole myRole;
    private UUID linkedListingId;
    private boolean allowListingApplications;
}
