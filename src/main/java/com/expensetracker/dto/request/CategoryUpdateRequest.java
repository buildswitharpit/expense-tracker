package com.expensetracker.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Payload accepted when replacing an existing category via PUT /api/categories/{id}.
 */
@Schema(description = "Request body used to update an existing category")
public record CategoryUpdateRequest(

        @Schema(description = "Unique, human-readable name of the category", example = "Groceries", maxLength = 100, requiredMode = Schema.RequiredMode.REQUIRED)
        @NotBlank(message = "Name must not be blank")
        @Size(max = 100, message = "Name must be at most 100 characters")
        String name,

        @Schema(description = "Optional longer-form description of what belongs in this category", example = "Supermarket and grocery store purchases", maxLength = 500)
        @Size(max = 500, message = "Description must be at most 500 characters")
        String description
) {
}
