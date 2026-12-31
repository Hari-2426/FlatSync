package com.flatsync.expense.requestdtos;

import jakarta.validation.constraints.NotNull;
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
public class ExpenseSplitRequestDTO {

    @NotNull(message = "memberId is required")
    private UUID memberId;

    private BigDecimal amount;
    private BigDecimal percentage;
}
