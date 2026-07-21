package com.expensetracker.exception;

/**
 * Thrown when an expense is looked up by id and no such expense exists.
 */
public class ExpenseNotFoundException extends NotFoundException {

    public ExpenseNotFoundException(Long id) {
        super("Expense not found with id: " + id);
    }
}
