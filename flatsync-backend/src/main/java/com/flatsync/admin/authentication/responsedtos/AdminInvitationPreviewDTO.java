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
public class AdminInvitationPreviewDTO {
    private boolean valid;
    private String fullName;
    private String emailMasked;
    private Instant expiresAt;
    private String message;
}
