package com.expensetracker.exception;

/**
 * Base type for every "the request conflicts with current state" failure (e.g. deleting
 * a category that still has expenses, or reusing a name that must be unique). Translated
 * into a 409 Conflict response by {@link GlobalExceptionHandler}.
 */
public abstract class ConflictException extends RuntimeException {

    protected ConflictException(String message) {
        super(message);
    }
}
