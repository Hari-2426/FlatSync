package com.flatsync.settlement.requestdtos;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SettlementCorrectionRequestDTO {

    @NotBlank(message = "Correction reason is required")
    @Size(max = 500)
    private String reason;
}
