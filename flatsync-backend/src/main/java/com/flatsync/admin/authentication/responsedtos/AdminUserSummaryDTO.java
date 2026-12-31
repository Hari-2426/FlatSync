package com.flatsync.admin.authentication.responsedtos;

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
public class AdminUserSummaryDTO {
    private UUID id;
    private String fullName;
    private String email;
    private Role role;
    private AccountStatus accountStatus;
    private boolean emailVerified;
    private boolean mustChangePassword;
    private Instant passwordChangedAt;
    private Instant lastLoginAt;
    private Instant createdAt;
}
