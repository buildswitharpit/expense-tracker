package com.expensetracker.exception;

/**
 * Thrown when creating or renaming a category to a name that another category already
 * uses (compared case-insensitively).
 */
public class DuplicateCategoryNameException extends ConflictException {

    public DuplicateCategoryNameException(String name) {
        super("A category with name '" + name + "' already exists");
    }
}
