package com.expensetracker.repository.spec;

import com.expensetracker.entity.Expense;
import org.springframework.data.jpa.domain.Specification;

import java.time.LocalDate;

/**
 * Composable {@link Specification} predicates for filtering {@link Expense} queries by
 * category and an inclusive date range. Each predicate returns {@code null} when its
 * filter value is absent, which Spring Data's {@link Specification#allOf} treats as
 * "no restriction" -- this avoids a combinatorial explosion of derived repository query
 * methods for every combination of optional filters.
 */
public final class ExpenseSpecifications {

    private ExpenseSpecifications() {
    }

    public static Specification<Expense> hasCategoryId(Long categoryId) {
        return (root, query, cb) -> categoryId == null
                ? null
                : cb.equal(root.get("category").get("id"), categoryId);
    }

    public static Specification<Expense> dateFrom(LocalDate from) {
        return (root, query, cb) -> from == null
                ? null
                : cb.greaterThanOrEqualTo(root.get("date"), from);
    }

    public static Specification<Expense> dateTo(LocalDate to) {
        return (root, query, cb) -> to == null
                ? null
                : cb.lessThanOrEqualTo(root.get("date"), to);
    }
}
