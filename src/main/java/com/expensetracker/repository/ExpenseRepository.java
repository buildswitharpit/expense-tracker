package com.expensetracker.repository;

import com.expensetracker.entity.Expense;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDate;
import java.util.List;

public interface ExpenseRepository extends JpaRepository<Expense, Long>, JpaSpecificationExecutor<Expense> {

    boolean existsByCategoryId(Long categoryId);

    /**
     * Used by the monthly report and CSV export: all expenses whose date falls within
     * the given inclusive range, with their category eagerly fetched to avoid N+1
     * lazy-loading queries while aggregating/writing rows.
     */
    @EntityGraph(attributePaths = "category")
    @Query("select e from Expense e where e.date between :from and :to")
    List<Expense> findByDateBetween(LocalDate from, LocalDate to);
}
