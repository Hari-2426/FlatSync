package com.flatsync.flatmate.responsedtos;

import com.flatsync.flatmate.enums.CompatibilityStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CompatibilityFactorResponseDTO {
    private String factor;
    private String label;
    private String candidateValue;
    private String viewerValue;
    private CompatibilityStatus status;
    private int weight;
    private int earnedPoints;
    private String explanation;
}
