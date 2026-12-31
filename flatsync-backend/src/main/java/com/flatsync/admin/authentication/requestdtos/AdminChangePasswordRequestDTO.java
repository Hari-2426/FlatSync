package com.flatsync.admin.authentication.requestdtos;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

@Data
public class AdminChangePasswordRequestDTO {
    @NotBlank
    private String currentPassword;

    @NotBlank
    private String newPassword;

    @NotBlank
    private String confirmNewPassword;

    @NotBlank
    @Pattern(regexp = "^\\d{6}$", message = "Enter the 6-digit verification code.")
    private String otp;
}
