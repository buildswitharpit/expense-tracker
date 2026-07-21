package com.expensetracker.exception;

/**
 * Thrown when a category is looked up by id and no such category exists.
 */
public class CategoryNotFoundException extends NotFoundException {

    public CategoryNotFoundException(Long id) {
        super("Category not found with id: " + id);
    }
}
