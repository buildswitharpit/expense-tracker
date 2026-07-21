package com.expensetracker.controller;

import com.expensetracker.dto.request.ExpenseCreateRequest;
import com.expensetracker.dto.request.ExpenseUpdateRequest;
import com.expensetracker.dto.response.ErrorResponse;
import com.expensetracker.dto.response.ExpenseResponse;
import com.expensetracker.service.ExpenseService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.parameters.RequestBody;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

/**
 * REST API for managing expenses: CRUD, filtered/paginated listing, and CSV export.
 * All endpoints operate on DTOs -- the underlying JPA entity is never exposed over the wire.
 */
@RestController
@RequestMapping("/api/expenses")
@Tag(name = "Expenses", description = "Create, read, update, delete, filter, and export expenses")
public class ExpenseController {

    private final ExpenseService expenseService;

    public ExpenseController(ExpenseService expenseService) {
        this.expenseService = expenseService;
    }

    @PostMapping
    @Operation(
            summary = "Create a new expense",
            description = "Creates an expense with an amount (must be greater than 0), a required category, and "
                    + "the date the expense actually occurred (which need not be today). Returns 404 if the "
                    + "categoryId does not refer to an existing category."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Expense created successfully",
                    content = @Content(schema = @Schema(implementation = ExpenseResponse.class))),
            @ApiResponse(responseCode = "400", description = "Request body failed validation (e.g. amount <= 0, missing categoryId/date, or malformed JSON)",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "No category exists with the given categoryId",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "500", description = "Unexpected server error",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    public ResponseEntity<ExpenseResponse> createExpense(
            @RequestBody(description = "Expense to create", required = true)
            @Valid @org.springframework.web.bind.annotation.RequestBody ExpenseCreateRequest request) {
        ExpenseResponse created = expenseService.create(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @GetMapping
    @Operation(
            summary = "List expenses",
            description = "Returns a paginated list of expenses. Supports optional filtering by exact categoryId "
                    + "and/or an inclusive expense-date range via from/to (either or both may be supplied). "
                    + "Standard Spring pagination/sorting via page, size, and sort query params "
                    + "(e.g. sort=date,desc). All filters can be combined."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Page of expenses returned successfully (may be empty)"),
            @ApiResponse(responseCode = "400", description = "Invalid query parameter (e.g. an unparseable date, categoryId, or sort expression)",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "500", description = "Unexpected server error",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    public ResponseEntity<Page<ExpenseResponse>> listExpenses(
            @Parameter(description = "Filter to only expenses in this category. Omit to include all categories.")
            @RequestParam(required = false) Long categoryId,
            @Parameter(description = "Filter to only expenses on or after this date (inclusive). Omit for no lower bound.", example = "2026-07-01")
            @RequestParam(required = false) LocalDate from,
            @Parameter(description = "Filter to only expenses on or before this date (inclusive). Omit for no upper bound.", example = "2026-07-31")
            @RequestParam(required = false) LocalDate to,
            @ParameterObject Pageable pageable) {
        Page<ExpenseResponse> page = expenseService.findAll(categoryId, from, to, pageable);
        return ResponseEntity.ok(page);
    }

    @GetMapping("/export")
    @Operation(
            summary = "Export expenses as CSV",
            description = "Streams every expense matching the given optional filters (same categoryId/from/to "
                    + "filters as the list endpoint -- omit all three to export every expense) as a CSV document "
                    + "with columns: id, date, category, description, amount. Rows are ordered by date ascending. "
                    + "Fields containing a comma, double quote, or line break are quoted per RFC 4180. The "
                    + "response is returned with Content-Type: text/csv and a Content-Disposition header prompting "
                    + "a browser download named expenses.csv."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "CSV document returned successfully",
                    content = @Content(mediaType = "text/csv")),
            @ApiResponse(responseCode = "400", description = "Invalid query parameter (e.g. an unparseable date or categoryId)",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "500", description = "Unexpected server error",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    public ResponseEntity<String> exportExpenses(
            @Parameter(description = "Filter to only expenses in this category. Omit to include all categories.")
            @RequestParam(required = false) Long categoryId,
            @Parameter(description = "Filter to only expenses on or after this date (inclusive). Omit for no lower bound.", example = "2026-07-01")
            @RequestParam(required = false) LocalDate from,
            @Parameter(description = "Filter to only expenses on or before this date (inclusive). Omit for no upper bound.", example = "2026-07-31")
            @RequestParam(required = false) LocalDate to) {
        String csv = expenseService.exportCsv(categoryId, from, to);
        ContentDisposition contentDisposition = ContentDisposition.attachment()
                .filename("expenses.csv")
                .build();
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType("text/csv;charset=UTF-8"))
                .header(HttpHeaders.CONTENT_DISPOSITION, contentDisposition.toString())
                .body(csv);
    }

    @GetMapping("/{id}")
    @Operation(
            summary = "Get a single expense by id",
            description = "Returns the full details of one expense. Returns 404 if no expense exists with the given id."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Expense found and returned",
                    content = @Content(schema = @Schema(implementation = ExpenseResponse.class))),
            @ApiResponse(responseCode = "404", description = "No expense exists with the given id",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "500", description = "Unexpected server error",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    public ResponseEntity<ExpenseResponse> getExpense(
            @Parameter(description = "Id of the expense to fetch", example = "1", required = true)
            @PathVariable Long id) {
        return ResponseEntity.ok(expenseService.findById(id));
    }

    @PutMapping("/{id}")
    @Operation(
            summary = "Fully replace an expense",
            description = "Replaces amount, description, category, and date of an existing expense. Returns 404 "
                    + "if no expense or no such category exists."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Expense updated successfully",
                    content = @Content(schema = @Schema(implementation = ExpenseResponse.class))),
            @ApiResponse(responseCode = "400", description = "Request body failed validation",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "No expense exists with the given id, or no category exists with the given categoryId",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "500", description = "Unexpected server error",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    public ResponseEntity<ExpenseResponse> updateExpense(
            @Parameter(description = "Id of the expense to update", example = "1", required = true)
            @PathVariable Long id,
            @RequestBody(description = "New full state of the expense", required = true)
            @Valid @org.springframework.web.bind.annotation.RequestBody ExpenseUpdateRequest request) {
        return ResponseEntity.ok(expenseService.update(id, request));
    }

    @DeleteMapping("/{id}")
    @Operation(
            summary = "Delete an expense",
            description = "Permanently deletes an expense by id. Returns 404 if no expense exists with the given id."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Expense deleted successfully, no content returned"),
            @ApiResponse(responseCode = "404", description = "No expense exists with the given id",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "500", description = "Unexpected server error",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    public ResponseEntity<Void> deleteExpense(
            @Parameter(description = "Id of the expense to delete", example = "1", required = true)
            @PathVariable Long id) {
        expenseService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
