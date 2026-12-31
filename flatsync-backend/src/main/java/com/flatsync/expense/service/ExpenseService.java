package com.flatsync.expense.service;

import com.flatsync.expense.requestdtos.CreateExpenseRequestDTO;
import com.flatsync.expense.requestdtos.ExpenseFilterRequestDTO;
import com.flatsync.expense.requestdtos.UpdateExpenseRequestDTO;
import com.flatsync.expense.responsedtos.ExpenseDetailsResponseDTO;
import com.flatsync.expense.responsedtos.ExpenseResponseDTO;
import com.flatsync.expense.responsedtos.ExpenseSummaryResponseDTO;

import java.util.UUID;

public interface ExpenseService {
    ExpenseResponseDTO createExpense(UUID userId, CreateExpenseRequestDTO request);
    ExpenseSummaryResponseDTO listExpenses(UUID userId, ExpenseFilterRequestDTO filter);
    ExpenseDetailsResponseDTO getExpenseDetails(UUID userId, UUID expenseId);
    ExpenseResponseDTO updateExpense(UUID userId, UUID expenseId, UpdateExpenseRequestDTO request);
    void reverseExpense(UUID userId, UUID expenseId, String reason);
    ExpenseResponseDTO confirmPayer(UUID userId, UUID expenseId);
    ExpenseResponseDTO rejectPayer(UUID userId, UUID expenseId, String reason);
}
