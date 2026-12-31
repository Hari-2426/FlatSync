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
public class ExpenseReportResponseDTO {
    private String scope; // PERSONAL | HOUSEHOLD
    private int months;
    private BigDecimal currentMonthTotal;
    private BigDecimal previousMonthTotal;
    private BigDecimal myTotalShare;
    private BigDecimal myTotalPaid;
    private String highestCategoryLabel;
    private BigDecimal highestCategoryAmount;
    private List<CategorySliceDTO> categories;
    private List<MonthlyPointDTO> monthly;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class CategorySliceDTO {
        private String category;
        private String label;
        private BigDecimal amount;
        private BigDecimal percentage;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class MonthlyPointDTO {
        private String month; // YYYY-MM
        private String label; // e.g. Dec 26
        private BigDecimal amount;
    }
}
