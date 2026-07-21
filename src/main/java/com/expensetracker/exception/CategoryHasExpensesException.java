package com.expensetracker.exception;

/**
 * Thrown when an attempt is made to delete a category that still has one or more
 * expenses assigned to it. Expenses are never silently cascade-deleted when a category
 * is removed -- the caller must reassign or delete those expenses first.
 */
public class CategoryHasExpensesException extends ConflictException {

    public CategoryHasExpensesException(Long categoryId) {
        super("Category with id " + categoryId + " still has expenses assigned to it and cannot be deleted. "
                + "Reassign or delete its expenses first.");
    }
}
