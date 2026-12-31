package com.flatsync.admin.householdmanagement.responsedtos;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

/**
 * Privacy-conscious household investigation view.
 * Strictly excludes compatibility scores, lifestyle preferences, private house rules,
 * expense balances, payment history, private task notes, and personal conversations.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AdminHouseholdDTO {
    private UUID id;
    private String name;
    private String city;
    private String locality;
    private String adminName;
    private int activeMembers;
    private int maximumMembers;
    private String status;
    private UUID linkedListingId;
    private Instant createdAt;
    private long reportCount;
}
