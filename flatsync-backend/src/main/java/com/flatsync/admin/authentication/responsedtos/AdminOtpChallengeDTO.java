package com.flatsync.admin.authentication.responsedtos;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AdminOtpChallengeDTO {
    private String email;
    private boolean otpRequired;
    private Instant expiresAt;
    private long resendCooldownSeconds;
    private String message;
}
