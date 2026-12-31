package com.flatsync.admin.usermanagement.requestdtos;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class SuspendUserRequestDTO {
    @NotBlank(message = "A reason is required.")
    @Size(min = 3, max = 500)
    private String reason;

    private Integer durationHours; // 24, 72, 168, 720, or custom >= 1
    private String internalNote;
}
