package com.flatsync.admin.usermanagement.responsedtos;

import com.flatsync.admin.moderation.entity.ModerationAction;
import com.flatsync.user.enums.AccountStatus;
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
public class AdminUserDetailDTO {
    private UUID id;
    private String fullName;
    private String email;
    private String phoneMasked;
    private String avatarUrl;
    private String city;
    private boolean emailVerified;
    private AccountStatus accountStatus;
    private boolean discoveryVisible;
    private Instant suspendedUntil;
    private String suspensionReason;
    private Instant createdAt;
    private Instant lastLoginAt;
    private long listingCount;
    private long receivedReportCount;
    private List<ModerationAction> moderationHistory;
}
