package com.expensetracker.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Representation of a category returned to API clients.
 */
@Schema(description = "A category as returned by the API")
public record CategoryResponse(

        @Schema(description = "Unique identifier of the category", example = "1")
        Long id,

        @Schema(description = "Unique, human-readable name of the category", example = "Groceries")
        String name,

        @Schema(description = "Longer-form description of what belongs in this category, if any", example = "Supermarket and grocery store purchases")
        String description
) {
}
