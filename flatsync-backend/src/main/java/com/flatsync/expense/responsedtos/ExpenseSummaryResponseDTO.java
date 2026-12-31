package com.flatsync.expense.responsedtos;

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
public class ExpenseSummaryResponseDTO {
    private BigDecimal myNetBalance;
    private BigDecimal householdSpendingThisMonth;
    private BigDecimal myShareThisMonth;
    private BigDecimal myPaidThisMonth;
    private long pendingPayerApprovals;
    private long pendingSettlements;
    private List<ExpenseResponseDTO> items;
    private String nextCursor;
    private boolean hasMore;
}
