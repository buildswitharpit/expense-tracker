package com.expensetracker.mapper;

import com.expensetracker.dto.request.ExpenseCreateRequest;
import com.expensetracker.dto.request.ExpenseUpdateRequest;
import com.expensetracker.dto.response.ExpenseResponse;
import com.expensetracker.entity.Category;
import com.expensetracker.entity.Expense;
import org.springframework.stereotype.Component;

/**
 * Explicit, hand-written mapping between {@link Expense} entities and their DTO
 * representations. Kept deliberately simple (no MapStruct) so the mapping logic is
 * easy to read and step through.
 */
@Component
public class ExpenseMapper {

    public Expense toEntity(ExpenseCreateRequest request, Category category) {
        return Expense.builder()
                .amount(request.amount())
                .description(request.description())
                .category(category)
                .date(request.date())
                .build();
    }

    /**
     * Applies a full-update request onto an existing managed entity in place.
     */
    public void applyUpdate(Expense expense, ExpenseUpdateRequest request, Category category) {
        expense.setAmount(request.amount());
        expense.setDescription(request.description());
        expense.setCategory(category);
        expense.setDate(request.date());
    }

    public ExpenseResponse toResponse(Expense expense) {
        Category category = expense.getCategory();
        ExpenseResponse.CategorySummary categorySummary = category == null
                ? null
                : new ExpenseResponse.CategorySummary(category.getId(), category.getName());
        return new ExpenseResponse(
                expense.getId(),
                expense.getAmount(),
                expense.getDescription(),
                categorySummary,
                expense.getDate(),
                expense.getCreatedAt()
        );
    }
}
