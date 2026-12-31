package com.flatsync.dashboard.responsedtos;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DailySummaryResponseDTO {
    private String greeting;
    private String displayName;
    private String firstName;
    private String formattedDate;
    private String isoDate;
    private String locationLabel;
    private String locationSource; // HOUSEHOLD | PROFILE | NONE
    private String timezone;
    private String householdTimezone;
    private String summaryText;
    private boolean hasActiveHousehold;
    private boolean isHouseholdAdmin;
    private UUID householdId;
    private String householdName;
    private boolean formerMemberWithPendingObligations;
    private int tasksDueToday;
    private int overdueTasks;
    private int pendingFinancialConfirmations;
    private int pendingRequests;
    private int totalAttentionCount;
    private Instant generatedAt;
}
