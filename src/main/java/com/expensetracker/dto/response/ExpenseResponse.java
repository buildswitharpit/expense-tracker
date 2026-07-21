package com.expensetracker.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Representation of an expense returned to API clients, with its category embedded as
 * a lightweight summary rather than a full {@link CategoryResponse}.
 */
@Schema(description = "An expense as returned by the API")
public record ExpenseResponse(

        @Schema(description = "Unique identifier of the expense", example = "1")
        Long id,

        @Schema(description = "Amount spent", example = "42.50")
        BigDecimal amount,

        @Schema(description = "Free-text note about the expense, if any", example = "Weekly grocery run")
        String description,

        @Schema(description = "Category this expense is assigned to")
        CategorySummary category,

        @Schema(description = "Date the expense occurred", example = "2026-07-15")
        LocalDate date,

        @Schema(description = "Timestamp the expense record was created, set automatically", example = "2026-07-15T18:32:00")
        LocalDateTime createdAt
) {

    @Schema(description = "Lightweight category reference embedded in an expense")
    public record CategorySummary(
            @Schema(description = "Id of the category", example = "1")
            Long id,
            @Schema(description = "Name of the category", example = "Groceries")
            String name
    ) {
    }
}
