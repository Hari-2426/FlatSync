package com.flatsync.expense.requestdtos;

import com.flatsync.expense.enums.ExpenseCategory;
import com.flatsync.expense.enums.SplitType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UpdateExpenseRequestDTO {

    @Size(max = 160)
    private String title;

    @Size(max = 1000)
    private String description;

    private ExpenseCategory category;
    private BigDecimal totalAmount;
    private LocalDate expenseDate;
    private UUID paidByUserId;
    private SplitType splitType;

    @Valid
    private List<ExpenseSplitRequestDTO> participants;

    @Size(max = 500)
    private String reason;
}
