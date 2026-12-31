package com.flatsync.admin.management.requestdtos;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class AdminReasonRequestDTO {
    @NotBlank(message = "A reason is required for this action.")
    @Size(min = 3, max = 500)
    private String reason;
}
