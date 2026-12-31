package com.flatsync.expense.requestdtos;

import com.flatsync.expense.enums.ExpenseCategory;
import com.flatsync.expense.enums.SplitType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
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
public class CreateExpenseRequestDTO {

    @NotBlank(message = "Expense title is required")
    @Size(max = 160)
    private String title;

    @Size(max = 1000)
    private String description;

    private ExpenseCategory category;

    @NotNull(message = "Amount is required")
    private BigDecimal totalAmount;

    private LocalDate expenseDate;

    private UUID paidByUserId;

    @NotNull(message = "Split type is required")
    private SplitType splitType;

    @NotEmpty(message = "Select at least one participant")
    @Valid
    private List<ExpenseSplitRequestDTO> participants;

    @Size(max = 120)
    private String idempotencyKey;
}
