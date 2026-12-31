package com.flatsync.expense.responsedtos;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ExpenseSplitResponseDTO {
    private UUID id;
    private UUID memberId;
    private String memberName;
    private String memberAvatarUrl;
    private BigDecimal shareAmount;
    private BigDecimal sharePercentage;
}
