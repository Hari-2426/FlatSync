package com.flatsync.admin.authentication.requestdtos;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class AdminEmailRequestDTO {
    @NotBlank @Email
    private String email;
}
