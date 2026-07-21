package com.expensetracker.controller;

import com.expensetracker.dto.request.CategoryCreateRequest;
import com.expensetracker.dto.request.CategoryUpdateRequest;
import com.expensetracker.dto.response.CategoryResponse;
import com.expensetracker.dto.response.ErrorResponse;
import com.expensetracker.service.CategoryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.parameters.RequestBody;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * REST API for managing spending categories. All endpoints operate on the
 * {@link CategoryResponse} DTO -- the underlying JPA entity is never exposed over the wire.
 */
@RestController
@RequestMapping("/api/categories")
@Tag(name = "Categories", description = "Create, read, update, and delete the categories expenses are grouped under")
public class CategoryController {

    private final CategoryService categoryService;

    public CategoryController(CategoryService categoryService) {
        this.categoryService = categoryService;
    }

    @PostMapping
    @Operation(
            summary = "Create a new category",
            description = "Creates a category from a unique name and an optional description. Category names "
                    + "are compared case-insensitively for uniqueness, so 'Groceries' and 'groceries' are "
                    + "considered the same category."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Category created successfully",
                    content = @Content(schema = @Schema(implementation = CategoryResponse.class))),
            @ApiResponse(responseCode = "400", description = "Request body failed validation (e.g. blank name, name/description too long, or malformed JSON)",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "409", description = "A category with the same name already exists",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "500", description = "Unexpected server error",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    public ResponseEntity<CategoryResponse> createCategory(
            @RequestBody(description = "Category to create", required = true)
            @Valid @org.springframework.web.bind.annotation.RequestBody CategoryCreateRequest request) {
        CategoryResponse created = categoryService.create(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @GetMapping
    @Operation(
            summary = "List all categories",
            description = "Returns every category as a simple (non-paginated) list. There is no expectation of "
                    + "a large number of spending categories in typical use, so pagination is intentionally "
                    + "omitted here."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "List of categories returned successfully (may be empty)"),
            @ApiResponse(responseCode = "500", description = "Unexpected server error",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    public ResponseEntity<List<CategoryResponse>> listCategories() {
        return ResponseEntity.ok(categoryService.findAll());
    }

    @GetMapping("/{id}")
    @Operation(
            summary = "Get a single category by id",
            description = "Returns the full details of one category. Returns 404 if no category exists with the given id."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Category found and returned",
                    content = @Content(schema = @Schema(implementation = CategoryResponse.class))),
            @ApiResponse(responseCode = "404", description = "No category exists with the given id",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "500", description = "Unexpected server error",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    public ResponseEntity<CategoryResponse> getCategory(
            @Parameter(description = "Id of the category to fetch", example = "1", required = true)
            @PathVariable Long id) {
        return ResponseEntity.ok(categoryService.findById(id));
    }

    @PutMapping("/{id}")
    @Operation(
            summary = "Update a category",
            description = "Replaces the name and description of an existing category. Returns 404 if no category "
                    + "exists with the given id, or 409 if another category already uses the new name."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Category updated successfully",
                    content = @Content(schema = @Schema(implementation = CategoryResponse.class))),
            @ApiResponse(responseCode = "400", description = "Request body failed validation",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "No category exists with the given id",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "409", description = "Another category already uses the requested name",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "500", description = "Unexpected server error",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    public ResponseEntity<CategoryResponse> updateCategory(
            @Parameter(description = "Id of the category to update", example = "1", required = true)
            @PathVariable Long id,
            @RequestBody(description = "New full state of the category", required = true)
            @Valid @org.springframework.web.bind.annotation.RequestBody CategoryUpdateRequest request) {
        return ResponseEntity.ok(categoryService.update(id, request));
    }

    @DeleteMapping("/{id}")
    @Operation(
            summary = "Delete a category",
            description = "Permanently deletes a category by id, but only if no expenses currently reference it -- "
                    + "expenses are never silently cascade-deleted along with their category. Reassign or delete a "
                    + "category's expenses first. Returns 404 if no category exists with the given id, or 409 if it "
                    + "still has expenses assigned to it."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Category deleted successfully, no content returned"),
            @ApiResponse(responseCode = "404", description = "No category exists with the given id",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "409", description = "The category still has one or more expenses assigned to it",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "500", description = "Unexpected server error",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    public ResponseEntity<Void> deleteCategory(
            @Parameter(description = "Id of the category to delete", example = "1", required = true)
            @PathVariable Long id) {
        categoryService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
