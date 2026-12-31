package com.flatsync.admin.management.requestdtos;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class CreateAdminRequestDTO {
    @NotBlank(message = "Full name is required.")
    @Size(min = 2, max = 100)
    private String fullName;

    @NotBlank(message = "Email address is required.")
    @Email(message = "Enter a valid email address.")
    @Size(max = 255)
    private String email;
}
