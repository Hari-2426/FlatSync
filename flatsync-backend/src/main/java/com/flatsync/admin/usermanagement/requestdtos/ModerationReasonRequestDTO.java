package com.flatsync.admin.usermanagement.requestdtos;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class ModerationReasonRequestDTO {
    @NotBlank(message = "A reason is required.")
    @Size(min = 3, max = 500)
    private String reason;

    @Size(max = 1000)
    private String internalNote;
}
