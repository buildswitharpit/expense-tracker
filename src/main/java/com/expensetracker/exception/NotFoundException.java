package com.expensetracker.exception;

/**
 * Base type for every "no such resource" failure. Translated into a 404 Not Found
 * response by {@link GlobalExceptionHandler}.
 */
public abstract class NotFoundException extends RuntimeException {

    protected NotFoundException(String message) {
        super(message);
    }
}
