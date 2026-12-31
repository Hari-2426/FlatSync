package com.flatsync.expense.exception;

import com.flatsync.exception.ResourceNotFoundException;

public class ExpenseNotFoundException extends ResourceNotFoundException {
    public ExpenseNotFoundException(String message) {
        super("EXPENSE_NOT_FOUND", message);
    }
}
