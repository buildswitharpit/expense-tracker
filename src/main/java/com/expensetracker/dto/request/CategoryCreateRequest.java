package com.expensetracker.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Payload accepted when creating a new category via POST /api/categories.
 */
@Schema(description = "Request body used to create a new category")
public record CategoryCreateRequest(

        @Schema(description = "Unique, human-readable name of the category", example = "Groceries", maxLength = 100, requiredMode = Schema.RequiredMode.REQUIRED)
        @NotBlank(message = "Name must not be blank")
        @Size(max = 100, message = "Name must be at most 100 characters")
        String name,

        @Schema(description = "Optional longer-form description of what belongs in this category", example = "Supermarket and grocery store purchases", maxLength = 500)
        @Size(max = 500, message = "Description must be at most 500 characters")
        String description
) {
}
