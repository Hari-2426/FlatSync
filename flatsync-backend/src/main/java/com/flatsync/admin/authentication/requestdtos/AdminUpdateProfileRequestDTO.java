package com.flatsync.admin.authentication.requestdtos;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class AdminUpdateProfileRequestDTO {
    @NotBlank
    @Size(min = 2, max = 100)
    private String fullName;
}
