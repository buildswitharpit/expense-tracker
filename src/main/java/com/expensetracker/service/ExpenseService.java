package com.expensetracker.service;

import com.expensetracker.dto.request.ExpenseCreateRequest;
import com.expensetracker.dto.request.ExpenseUpdateRequest;
import com.expensetracker.dto.response.ExpenseResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.time.LocalDate;

public interface ExpenseService {

    ExpenseResponse create(ExpenseCreateRequest request);

    Page<ExpenseResponse> findAll(Long categoryId, LocalDate from, LocalDate to, Pageable pageable);

    ExpenseResponse findById(Long id);

    ExpenseResponse update(Long id, ExpenseUpdateRequest request);

    void delete(Long id);

    /**
     * Builds a CSV document (as a String) of every expense matching the given optional
     * filters, in the same combination as {@link #findAll}.
     */
    String exportCsv(Long categoryId, LocalDate from, LocalDate to);
}
