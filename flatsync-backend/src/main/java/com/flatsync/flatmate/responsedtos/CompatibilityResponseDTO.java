package com.flatsync.flatmate.responsedtos;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.List;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CompatibilityResponseDTO {
    private Integer score; // null when < 3 comparable factors
    private int comparedFactors;
    private int totalPossibleFactors;
    private int applicableWeight;
    private int earnedWeight;
    private boolean sufficientData;
    private List<CompatibilityFactorResponseDTO> factors;
}
