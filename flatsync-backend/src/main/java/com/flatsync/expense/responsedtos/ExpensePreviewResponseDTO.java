package com.flatsync.expense.responsedtos;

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
public class ExpensePreviewResponseDTO {
    private BigDecimal totalAmount;
    private BigDecimal allocatedAmount;
    private BigDecimal remainingAmount;
    private boolean valid;
    private String summaryText;
    private String errorMessage;
    private List<PreviewShareDTO> shares;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class PreviewShareDTO {
        private UUID memberId;
        private String memberName;
        private BigDecimal shareAmount;
        private BigDecimal sharePercentage;
    }
}
