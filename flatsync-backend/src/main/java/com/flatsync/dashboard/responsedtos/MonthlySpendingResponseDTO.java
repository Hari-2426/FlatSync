package com.flatsync.dashboard.responsedtos;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MonthlySpendingResponseDTO {
    private String month; // YYYY-MM
    private String label; // e.g. Dec 26
    private String fullLabel; // e.g. December 2026
    private BigDecimal amount;
    private BigDecimal previousAmount;
    private BigDecimal changePercent;
    private boolean beforeJoined;
    private boolean partialMonth;
}
