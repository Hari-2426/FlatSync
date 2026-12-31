package com.flatsync.groupcompatibility.responsedtos;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class GroupCompatibilityResponseDTO {

    private Integer score; // Final rounded percentage (0-100), null if insufficient data
    private BigDecimal scoreDecimal; // Exact decimal precision before display rounding (e.g. 75.50, 60.33)
    private String label;
    private boolean sufficientData;
    private boolean limitedComparison;
    private int comparedMembers;
    private int totalActiveMembers;
    private int comparedFactorsCount;
    private int totalFactorsCount;
    private int averageWeightPct;
    private int minimumWeightPct;
    private String coverageText;
    private String privacyNote;
    private Integer personalScore; // Optional: populated ONLY for admin "Check household compatibility"
    private String locationSuitability; // Evaluated separately from member lifestyle score
    private List<String> matches;
    private List<String> discussions;
    private List<String> unavailableFactors;
    private List<CompatibilityFactorResponseDTO> factors;
}
