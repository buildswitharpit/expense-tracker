package com.expensetracker.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.util.List;

/**
 * Summary of spending for a single calendar month: the grand total, the total number
 * of expenses, and a per-category breakdown sorted by subtotal descending.
 */
@Schema(description = "Spending summary for a single calendar month")
public record MonthlyReportResponse(

        @Schema(description = "Year the report covers", example = "2026")
        int year,

        @Schema(description = "Month the report covers (1-12)", example = "7")
        int month,

        @Schema(description = "Total amount spent across all categories in the month", example = "845.30")
        BigDecimal totalAmount,

        @Schema(description = "Total number of expenses recorded in the month", example = "12")
        long totalCount,

        @Schema(description = "Per-category breakdown, sorted by subtotal descending")
        List<CategoryBreakdown> breakdown
) {

    @Schema(description = "Spending subtotal for a single category within a monthly report")
    public record CategoryBreakdown(
            @Schema(description = "Id of the category", example = "1")
            Long categoryId,
            @Schema(description = "Name of the category", example = "Groceries")
            String categoryName,
            @Schema(description = "Total amount spent in this category during the month", example = "312.10")
            BigDecimal subtotal,
            @Schema(description = "Number of expenses in this category during the month", example = "5")
            long count
    ) {
    }
}
