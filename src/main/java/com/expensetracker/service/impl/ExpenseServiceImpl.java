package com.expensetracker.service.impl;

import com.expensetracker.dto.request.ExpenseCreateRequest;
import com.expensetracker.dto.request.ExpenseUpdateRequest;
import com.expensetracker.dto.response.ExpenseResponse;
import com.expensetracker.entity.Category;
import com.expensetracker.entity.Expense;
import com.expensetracker.exception.CategoryNotFoundException;
import com.expensetracker.exception.ExpenseNotFoundException;
import com.expensetracker.mapper.ExpenseMapper;
import com.expensetracker.repository.CategoryRepository;
import com.expensetracker.repository.ExpenseRepository;
import com.expensetracker.repository.spec.ExpenseSpecifications;
import com.expensetracker.service.ExpenseService;
import com.expensetracker.util.CsvUtil;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
@Transactional
public class ExpenseServiceImpl implements ExpenseService {

    private final ExpenseRepository expenseRepository;
    private final CategoryRepository categoryRepository;
    private final ExpenseMapper expenseMapper;

    public ExpenseServiceImpl(ExpenseRepository expenseRepository, CategoryRepository categoryRepository,
                               ExpenseMapper expenseMapper) {
        this.expenseRepository = expenseRepository;
        this.categoryRepository = categoryRepository;
        this.expenseMapper = expenseMapper;
    }

    @Override
    public ExpenseResponse create(ExpenseCreateRequest request) {
        Category category = getCategoryOrThrow(request.categoryId());
        Expense expense = expenseMapper.toEntity(request, category);
        Expense saved = expenseRepository.save(expense);
        return expenseMapper.toResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ExpenseResponse> findAll(Long categoryId, LocalDate from, LocalDate to, Pageable pageable) {
        Specification<Expense> spec = buildFilterSpec(categoryId, from, to);
        return expenseRepository.findAll(spec, pageable).map(expenseMapper::toResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public ExpenseResponse findById(Long id) {
        return expenseMapper.toResponse(getExpenseOrThrow(id));
    }

    @Override
    public ExpenseResponse update(Long id, ExpenseUpdateRequest request) {
        Expense expense = getExpenseOrThrow(id);
        Category category = getCategoryOrThrow(request.categoryId());
        expenseMapper.applyUpdate(expense, request, category);
        Expense saved = expenseRepository.save(expense);
        return expenseMapper.toResponse(saved);
    }

    @Override
    public void delete(Long id) {
        Expense expense = getExpenseOrThrow(id);
        expenseRepository.delete(expense);
    }

    @Override
    @Transactional(readOnly = true)
    public String exportCsv(Long categoryId, LocalDate from, LocalDate to) {
        Specification<Expense> spec = buildFilterSpec(categoryId, from, to);
        List<Expense> expenses = expenseRepository.findAll(spec, Sort.by(Sort.Direction.ASC, "date"));
        return CsvUtil.toCsv(expenses);
    }

    private Specification<Expense> buildFilterSpec(Long categoryId, LocalDate from, LocalDate to) {
        return Specification.allOf(
                ExpenseSpecifications.hasCategoryId(categoryId),
                ExpenseSpecifications.dateFrom(from),
                ExpenseSpecifications.dateTo(to)
        );
    }

    private Expense getExpenseOrThrow(Long id) {
        return expenseRepository.findById(id)
                .orElseThrow(() -> new ExpenseNotFoundException(id));
    }

    private Category getCategoryOrThrow(Long categoryId) {
        return categoryRepository.findById(categoryId)
                .orElseThrow(() -> new CategoryNotFoundException(categoryId));
    }
}
