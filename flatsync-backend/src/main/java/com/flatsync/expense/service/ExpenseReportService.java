package com.flatsync.expense.service;

import com.flatsync.expense.responsedtos.ExpenseReportResponseDTO;

import java.util.List;
import java.util.UUID;

public interface ExpenseReportService {
    ExpenseReportResponseDTO getSummary(UUID userId, String scope, int months);
    List<ExpenseReportResponseDTO.CategorySliceDTO> getCategories(UUID userId, String scope, int months);
    List<ExpenseReportResponseDTO.MonthlyPointDTO> getMonthly(UUID userId, String scope, int months);
}
