package com.expensetracker.controller;

import com.expensetracker.dto.response.ErrorResponse;
import com.expensetracker.dto.response.MonthlyReportResponse;
import com.expensetracker.service.ReportService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST API for spending reports. Currently offers a single monthly summary; all
 * endpoints operate on DTOs -- the underlying JPA entities are never exposed over the wire.
 */
@RestController
@RequestMapping("/api/reports")
@Tag(name = "Reports", description = "Aggregate spending reports")
public class ReportController {

    private final ReportService reportService;

    public ReportController(ReportService reportService) {
        this.reportService = reportService;
    }

    @GetMapping("/monthly")
    @Operation(
            summary = "Get the spending summary for a calendar month",
            description = "Aggregates every expense whose date falls within the given calendar month (year + "
                    + "month, both required) into: the total amount spent, the total number of expenses, and a "
                    + "per-category breakdown (category name, subtotal, count) sorted by subtotal descending. "
                    + "Returns zeroes and an empty breakdown if no expenses fall in the month."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Monthly report computed and returned successfully",
                    content = @Content(schema = @Schema(implementation = MonthlyReportResponse.class))),
            @ApiResponse(responseCode = "400", description = "year or month query parameter is missing, or month is outside 1-12",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "500", description = "Unexpected server error",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    public ResponseEntity<MonthlyReportResponse> monthlyReport(
            @Parameter(description = "Calendar year of the report", example = "2026", required = true)
            @RequestParam int year,
            @Parameter(description = "Calendar month of the report (1-12)", example = "7", required = true)
            @RequestParam int month) {
        return ResponseEntity.ok(reportService.monthlyReport(year, month));
    }
}
