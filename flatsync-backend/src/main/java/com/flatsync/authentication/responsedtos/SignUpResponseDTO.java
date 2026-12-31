package com.flatsync.authentication.responsedtos;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SignUpResponseDTO {

    private String email;
    private Instant expiresAt;
    private int expirationMinutes;
    private int resendCooldownSeconds;
}
