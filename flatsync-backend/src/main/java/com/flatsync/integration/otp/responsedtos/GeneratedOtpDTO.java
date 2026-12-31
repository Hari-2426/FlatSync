package com.flatsync.integration.otp.responsedtos;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class GeneratedOtpDTO {

    private String plainOtp;
    private Instant expiresAt;
    private int expirationMinutes;
    private int resendCooldownSeconds;
}
