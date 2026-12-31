package com.flatsync.admin.management.responsedtos;

import com.flatsync.user.enums.AccountStatus;
import com.flatsync.user.enums.Role;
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
public class AdminAccountResponseDTO {
    private UUID id;
    private String fullName;
    private String email;
    private Role role;
    private AccountStatus accountStatus;
    private boolean emailVerified;
    private String createdByName;
    private Instant invitationSentAt;
    private Instant invitationExpiresAt;
    private String invitationStatus;
    private boolean deliveryFailed;
    private String deliveryError;
    private Instant lastLoginAt;
    private Instant createdAt;
    private String suspensionReason;
}
