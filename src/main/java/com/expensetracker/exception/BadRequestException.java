package com.expensetracker.exception;

/**
 * Base type for malformed-request failures that aren't bean-validation errors on a
 * request body (e.g. an out-of-range {@code month} query parameter on the monthly
 * report endpoint). Translated into a 400 Bad Request response by
 * {@link GlobalExceptionHandler}.
 */
public abstract class BadRequestException extends RuntimeException {

    protected BadRequestException(String message) {
        super(message);
    }
}
