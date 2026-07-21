package com.expensetracker.service;

import com.expensetracker.dto.response.MonthlyReportResponse;

public interface ReportService {

    /**
     * Builds the spending summary for the given calendar month: total amount, total
     * expense count, and a per-category breakdown sorted by subtotal descending.
     * Throws {@link com.expensetracker.exception.InvalidReportPeriodException} if
     * {@code month} is outside 1-12.
     */
    MonthlyReportResponse monthlyReport(int year, int month);
}
