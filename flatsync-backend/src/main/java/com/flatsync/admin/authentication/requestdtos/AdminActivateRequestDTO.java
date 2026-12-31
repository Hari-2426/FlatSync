package com.flatsync.admin.authentication.requestdtos;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class AdminActivateRequestDTO {
    @NotBlank(message = "Activation token is required.")
    private String token;

    @NotBlank(message = "Password is required.")
    private String password;

    @NotBlank(message = "Confirm password is required.")
    private String confirmPassword;
}
