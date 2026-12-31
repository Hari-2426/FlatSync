package com.flatsync.household.responsedtos;

import com.flatsync.household.enums.AdminTransferStatus;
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
public class AdminTransferResponseDTO {

    private UUID id;
    private UUID householdId;
    private String householdName;
    private UUID fromAdminId;
    private String fromAdminName;
    private UUID toMemberId;
    private String toMemberName;
    private AdminTransferStatus status;
    private Instant expiresAt;
    private Instant createdAt;
}
