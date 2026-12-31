package com.flatsync.expense.requestdtos;

import com.flatsync.expense.enums.SplitType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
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
public class ExpensePreviewRequestDTO {

    @NotNull
    private BigDecimal totalAmount;

    @NotNull
    private SplitType splitType;

    @NotEmpty
    @Valid
    private List<ExpenseSplitRequestDTO> participants;
}
