package com.flatsync.admin.authentication.responsedtos;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AdminAuthSessionResponseDTO {
    private String accessToken;
    private String tokenType;
    private long expiresIn;
    private boolean mustChangePassword;
    private AdminUserSummaryDTO admin;
}
