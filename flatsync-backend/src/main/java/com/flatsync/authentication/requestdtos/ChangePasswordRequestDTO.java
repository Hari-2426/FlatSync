package com.flatsync.authentication.requestdtos;

import com.flatsync.authentication.constants.AuthConstants;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ChangePasswordRequestDTO {

    @NotBlank(message = "Current password is required.")
    private String currentPassword;

    @NotBlank(message = "New password is required.")
    @Pattern(regexp = AuthConstants.PASSWORD_REGEX, message = AuthConstants.PASSWORD_POLICY_MESSAGE)
    private String newPassword;
}
