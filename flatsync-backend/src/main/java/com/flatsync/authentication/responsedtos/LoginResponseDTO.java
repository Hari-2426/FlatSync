package com.flatsync.authentication.responsedtos;

import com.flatsync.user.enums.Role;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LoginResponseDTO {

    private String accessToken;
    private String tokenType;
    private long expiresIn;
    private AuthUserSummaryDTO user;

    @Getter
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class AuthUserSummaryDTO {
        private UUID id;
        private String fullName;
        private String email;
        private Role role;
    }
}
