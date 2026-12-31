package com.flatsync.expense.service;

import com.flatsync.expense.enums.SplitType;
import com.flatsync.expense.requestdtos.ExpenseSplitRequestDTO;
import com.flatsync.expense.responsedtos.ExpensePreviewResponseDTO;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public interface ExpenseSplitService {
    Map<UUID, BigDecimal> calculateAllocations(BigDecimal totalAmount, SplitType splitType, List<ExpenseSplitRequestDTO> participants);
    ExpensePreviewResponseDTO preview(UUID userId, BigDecimal totalAmount, SplitType splitType, List<ExpenseSplitRequestDTO> participants);
}
