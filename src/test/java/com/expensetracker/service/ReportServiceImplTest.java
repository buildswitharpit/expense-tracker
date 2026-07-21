package com.expensetracker.service;

import com.expensetracker.dto.response.MonthlyReportResponse;
import com.expensetracker.entity.Category;
import com.expensetracker.entity.Expense;
import com.expensetracker.exception.InvalidReportPeriodException;
import com.expensetracker.repository.ExpenseRepository;
import com.expensetracker.service.impl.ReportServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

/**
 * Unit tests for {@link ReportServiceImpl}: correct arithmetic aggregation by category,
 * descending sort of the breakdown, the zero-expense edge case, and invalid month/year
 * validation.
 */
@ExtendWith(MockitoExtension.class)
class ReportServiceImplTest {

    @Mock
    private ExpenseRepository expenseRepository;

    private ReportServiceImpl reportService;

    private Category groceries;
    private Category transport;

    @BeforeEach
    void setUp() {
        reportService = new ReportServiceImpl(expenseRepository);
        groceries = Category.builder().id(1L).name("Groceries").build();
        transport = Category.builder().id(2L).name("Transport").build();
    }

    @Test
    void monthlyReport_aggregatesTotalsAndPerCategoryBreakdown_sortedBySubtotalDescending() {
        LocalDate start = LocalDate.of(2026, 7, 1);
        LocalDate end = LocalDate.of(2026, 7, 31);

        List<Expense> expenses = List.of(
                expense(1L, "20.00", groceries, LocalDate.of(2026, 7, 3)),
                expense(2L, "30.00", groceries, LocalDate.of(2026, 7, 10)),
                expense(3L, "100.00", transport, LocalDate.of(2026, 7, 15))
        );
        when(expenseRepository.findByDateBetween(start, end)).thenReturn(expenses);

        MonthlyReportResponse report = reportService.monthlyReport(2026, 7);

        assertThat(report.year()).isEqualTo(2026);
        assertThat(report.month()).isEqualTo(7);
        assertThat(report.totalAmount()).isEqualByComparingTo("150.00");
        assertThat(report.totalCount()).isEqualTo(3);

        assertThat(report.breakdown()).hasSize(2);
        // Transport subtotal (100.00) is larger than Groceries (50.00), so it must come first.
        assertThat(report.breakdown().get(0).categoryName()).isEqualTo("Transport");
        assertThat(report.breakdown().get(0).subtotal()).isEqualByComparingTo("100.00");
        assertThat(report.breakdown().get(0).count()).isEqualTo(1);

        assertThat(report.breakdown().get(1).categoryName()).isEqualTo("Groceries");
        assertThat(report.breakdown().get(1).subtotal()).isEqualByComparingTo("50.00");
        assertThat(report.breakdown().get(1).count()).isEqualTo(2);
    }

    @Test
    void monthlyReport_returnsZeroTotalsAndEmptyBreakdown_whenNoExpensesInMonth() {
        LocalDate start = LocalDate.of(2026, 2, 1);
        LocalDate end = LocalDate.of(2026, 2, 28);
        when(expenseRepository.findByDateBetween(start, end)).thenReturn(List.of());

        MonthlyReportResponse report = reportService.monthlyReport(2026, 2);

        assertThat(report.totalAmount()).isEqualByComparingTo("0.00");
        assertThat(report.totalCount()).isZero();
        assertThat(report.breakdown()).isEmpty();
    }

    @Test
    void monthlyReport_usesCorrectDateRange_forLeapFebruary() {
        LocalDate start = LocalDate.of(2028, 2, 1);
        LocalDate end = LocalDate.of(2028, 2, 29);
        when(expenseRepository.findByDateBetween(start, end)).thenReturn(List.of());

        reportService.monthlyReport(2028, 2);

        // The mock only stubs findByDateBetween for the exact leap-year end date; if the
        // service computed the wrong end-of-month, Mockito would return null here and the
        // NPE would fail the test before reaching this line.
    }

    @Test
    void monthlyReport_throwsInvalidReportPeriod_whenMonthIsTooLow() {
        assertThatThrownBy(() -> reportService.monthlyReport(2026, 0))
                .isInstanceOf(InvalidReportPeriodException.class);
    }

    @Test
    void monthlyReport_throwsInvalidReportPeriod_whenMonthIsTooHigh() {
        assertThatThrownBy(() -> reportService.monthlyReport(2026, 13))
                .isInstanceOf(InvalidReportPeriodException.class);
    }

    @Test
    void monthlyReport_throwsInvalidReportPeriod_whenYearIsNotPositive() {
        assertThatThrownBy(() -> reportService.monthlyReport(0, 5))
                .isInstanceOf(InvalidReportPeriodException.class);
    }

    private Expense expense(Long id, String amount, Category category, LocalDate date) {
        return Expense.builder()
                .id(id)
                .amount(new BigDecimal(amount))
                .category(category)
                .date(date)
                .build();
    }
}
