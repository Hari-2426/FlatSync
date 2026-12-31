package com.flatsync.groupcompatibility.responsedtos;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * Internal aggregate-safe member score model.
 * NEVER exposes member identity or individual score to other household members/applicants.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MemberCompatibilityResponseDTO {

    private BigDecimal score;
    private int comparableFactors;
    private boolean sufficientData;
}
