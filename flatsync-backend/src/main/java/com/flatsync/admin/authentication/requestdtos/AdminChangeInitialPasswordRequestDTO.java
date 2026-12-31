package com.flatsync.admin.authentication.requestdtos;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class AdminChangeInitialPasswordRequestDTO {
    @NotBlank
    private String currentPassword;

    @NotBlank
    private String newPassword;

    @NotBlank
    private String confirmNewPassword;
}
