package com.expensetracker.exception;

/**
 * Thrown when the {@code year}/{@code month} query parameters supplied to the monthly
 * report endpoint are present but out of a sensible range (e.g. month outside 1-12).
 */
public class InvalidReportPeriodException extends BadRequestException {

    public InvalidReportPeriodException(String message) {
        super(message);
    }
}
