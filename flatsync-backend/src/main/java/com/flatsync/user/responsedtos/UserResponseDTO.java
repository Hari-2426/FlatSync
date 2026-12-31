package com.flatsync.user.responsedtos;

import com.flatsync.user.enums.AccountStatus;
import com.flatsync.user.enums.Role;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserResponseDTO {

    private UUID id;
    private String fullName;
    private String email;
    private Role role;
    private AccountStatus accountStatus;
    private boolean emailVerified;
    private boolean onboardingCompleted;
    private Instant lastLoginAt;
    private Instant createdAt;
}
