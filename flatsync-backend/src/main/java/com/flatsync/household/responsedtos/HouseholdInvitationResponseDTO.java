package com.flatsync.household.responsedtos;

import com.flatsync.groupcompatibility.responsedtos.GroupCompatibilityResponseDTO;
import com.flatsync.household.enums.InvitationStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class HouseholdInvitationResponseDTO {

    private UUID id;
    private UUID householdId;
    private String householdName;
    private String city;
    private String locality;
    private String bhkConfiguration;
    private int activeMembers;
    private int maximumMembers;
    private int availableSpaces;
    private String invitedByName;
    private String invitedUserName;
    private InvitationStatus status;
    private int maximumUses;
    private int usedCount;
    private Instant expiresAt;
    private Instant createdAt;
    // Populated ONLY once at generation time — never retrieved from DB afterwards
    private String invitationCode;
    private String invitationToken;
    private String invitationLink;
    private List<HouseholdRuleResponseDTO> rules;
    private GroupCompatibilityResponseDTO compatibility;
}
