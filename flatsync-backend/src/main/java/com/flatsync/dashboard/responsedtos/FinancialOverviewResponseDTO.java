package com.flatsync.dashboard.responsedtos;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FinancialOverviewResponseDTO {
    private boolean available;
    private boolean restrictedFormerMember;
    private UUID householdId;
    private String householdName;
    private String currency;
    private String scope; // PERSONAL | HOUSEHOLD
    private int months;
    private BigDecimal netBalance;
    private String balanceState; // OWED | OWES | SETTLED
    private BigDecimal pendingSent;
    private BigDecimal pendingReceived;
    private BigDecimal mySpendingThisMonth;
    private BigDecimal scopeSpendingThisMonth;
    private BigDecimal previousPeriodSpending;
    private BigDecimal changePercent;
    private boolean comparisonAvailable;
    private boolean mtdComparison;
    private String comparisonLabel;
    private String comparisonMessage;
    private boolean hasAnySpending;
    private String joinedMonth; // YYYY-MM
    private List<MonthlySpendingResponseDTO> monthly;
}
