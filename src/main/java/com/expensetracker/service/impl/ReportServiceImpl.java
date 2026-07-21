package com.expensetracker.service.impl;

import com.expensetracker.dto.response.MonthlyReportResponse;
import com.expensetracker.entity.Category;
import com.expensetracker.entity.Expense;
import com.expensetracker.exception.InvalidReportPeriodException;
import com.expensetracker.repository.ExpenseRepository;
import com.expensetracker.service.ReportService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@Transactional(readOnly = true)
public class ReportServiceImpl implements ReportService {

    private final ExpenseRepository expenseRepository;

    public ReportServiceImpl(ExpenseRepository expenseRepository) {
        this.expenseRepository = expenseRepository;
    }

    @Override
    public MonthlyReportResponse monthlyReport(int year, int month) {
        if (month < 1 || month > 12) {
            throw new InvalidReportPeriodException("month must be between 1 and 12, but was: " + month);
        }
        if (year < 1) {
            throw new InvalidReportPeriodException("year must be a positive number, but was: " + year);
        }

        YearMonth period = YearMonth.of(year, month);
        LocalDate start = period.atDay(1);
        LocalDate end = period.atEndOfMonth();

        List<Expense> expenses = expenseRepository.findByDateBetween(start, end);

        BigDecimal totalAmount = expenses.stream()
                .map(Expense::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        Map<Long, CategoryAccumulator> byCategory = new LinkedHashMap<>();
        for (Expense expense : expenses) {
            Category category = expense.getCategory();
            byCategory.computeIfAbsent(category.getId(), id -> new CategoryAccumulator(category.getId(), category.getName()))
                    .add(expense.getAmount());
        }

        List<MonthlyReportResponse.CategoryBreakdown> breakdown = new ArrayList<>(byCategory.size());
        for (CategoryAccumulator acc : byCategory.values()) {
            breakdown.add(new MonthlyReportResponse.CategoryBreakdown(acc.categoryId, acc.categoryName, acc.subtotal, acc.count));
        }
        breakdown.sort(Comparator.comparing(MonthlyReportResponse.CategoryBreakdown::subtotal).reversed());

        return new MonthlyReportResponse(year, month, totalAmount, expenses.size(), breakdown);
    }

    /**
     * Small mutable running total used only while aggregating a single monthly report;
     * never exposed outside this method.
     */
    private static final class CategoryAccumulator {
        private final Long categoryId;
        private final String categoryName;
        private BigDecimal subtotal = BigDecimal.ZERO;
        private long count = 0;

        private CategoryAccumulator(Long categoryId, String categoryName) {
            this.categoryId = categoryId;
            this.categoryName = categoryName;
        }

        private void add(BigDecimal amount) {
            subtotal = subtotal.add(amount);
            count++;
        }
    }
}
