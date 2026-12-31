package com.flatsync.household.responsedtos;

import com.flatsync.groupcompatibility.responsedtos.GroupCompatibilityResponseDTO;
import com.flatsync.household.enums.JoinRequestStatus;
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
public class HouseholdJoinRequestResponseDTO {

    private UUID id;
    private UUID householdId;
    private String householdName;
    private String city;
    private String locality;
    private UUID applicantId;
    private UUID applicantProfileId;
    private String applicantName;
    private String applicantAvatarUrl;
    private String applicantOccupation;
    private String message;
    private JoinRequestStatus status;
    private GroupCompatibilityResponseDTO compatibility;
    private Instant createdAt;
    private Instant reviewedAt;
}
