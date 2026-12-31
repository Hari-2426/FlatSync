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
public class VerifyResetOtpResponseDTO {

    private boolean verified;
    private String email;
    private String resetToken;
    private Instant expiresAt;
}
