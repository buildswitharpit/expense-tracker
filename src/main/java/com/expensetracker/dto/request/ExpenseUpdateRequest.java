package com.expensetracker.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Payload accepted when fully replacing an existing expense via PUT /api/expenses/{id}.
 */
@Schema(description = "Request body used to update an existing expense")
public record ExpenseUpdateRequest(

        @Schema(description = "Amount spent, must be greater than zero", example = "42.50", requiredMode = Schema.RequiredMode.REQUIRED)
        @NotNull(message = "Amount must not be null")
        @Positive(message = "Amount must be greater than 0")
        BigDecimal amount,

        @Schema(description = "Optional free-text note about the expense", example = "Weekly grocery run, incl. snacks, drinks", maxLength = 500)
        @Size(max = 500, message = "Description must be at most 500 characters")
        String description,

        @Schema(description = "Id of the category this expense belongs to", example = "1", requiredMode = Schema.RequiredMode.REQUIRED)
        @NotNull(message = "Category id must not be null")
        Long categoryId,

        @Schema(description = "Date the expense occurred (not necessarily today)", example = "2026-07-15", requiredMode = Schema.RequiredMode.REQUIRED)
        @NotNull(message = "Date must not be null")
        LocalDate date
) {
}
