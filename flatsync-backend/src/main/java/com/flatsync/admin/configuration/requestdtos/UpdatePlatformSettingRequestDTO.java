package com.flatsync.admin.configuration.requestdtos;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class UpdatePlatformSettingRequestDTO {
    @NotBlank(message = "Setting value is required.")
    @Size(max = 255)
    private String value;

    @Size(max = 300)
    private String reason;
}
