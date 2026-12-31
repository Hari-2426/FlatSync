package com.flatsync.expense.responsedtos;

import com.flatsync.expense.enums.ExpenseCategory;
import com.flatsync.expense.enums.ExpenseStatus;
import com.flatsync.expense.enums.SplitType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ExpenseResponseDTO {
    private UUID id;
    private UUID householdId;
    private String title;
    private String description;
    private ExpenseCategory category;
    private String categoryLabel;
    private String categoryIcon;
    private BigDecimal totalAmount;
    private String currency;
    private LocalDate expenseDate;
    private SplitType splitType;
    private ExpenseStatus status;

    private UUID createdByUserId;
    private String createdByName;
    private UUID paidByUserId;
    private String paidByName;
    private String paidByAvatarUrl;
    private boolean paidByMe;

    private BigDecimal myShareAmount;
    private BigDecimal myNetImpact; // positive = owed to me, negative = I owe
    private int participantCount;
    private List<ExpenseSplitResponseDTO> splits;

    private boolean canEdit;
    private boolean canDelete;
    private boolean canConfirmPayer;
    private long version;
    private Instant createdAt;
    private Instant updatedAt;
}
