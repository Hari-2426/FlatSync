package com.flatsync.household.responsedtos;

import com.flatsync.household.enums.HouseholdRole;
import com.flatsync.household.enums.MembershipStatus;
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
public class HouseholdMemberResponseDTO {

    private UUID id;
    private UUID userId;
    private UUID profileId;
    private String displayName;
    private String avatarUrl;
    private String occupation;
    private HouseholdRole role;
    private MembershipStatus status;
    private boolean emailVerified;
    private boolean self;
    private Instant joinedAt;
}
