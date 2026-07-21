package com.expensetracker.service;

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
import com.expensetracker.service.impl.ExpenseServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Unit tests for {@link ExpenseServiceImpl}, using Mockito to isolate the service from
 * the repository/persistence layer entirely.
 */
@ExtendWith(MockitoExtension.class)
class ExpenseServiceImplTest {

    @Mock
    private ExpenseRepository expenseRepository;

    @Mock
    private CategoryRepository categoryRepository;

    private final ExpenseMapper expenseMapper = new ExpenseMapper();

    private ExpenseServiceImpl expenseService;

    private Category groceries;
    private Expense sampleExpense;

    @BeforeEach
    void setUp() {
        expenseService = new ExpenseServiceImpl(expenseRepository, categoryRepository, expenseMapper);
        groceries = Category.builder().id(1L).name("Groceries").build();
        sampleExpense = Expense.builder()
                .id(10L)
                .amount(new BigDecimal("42.50"))
                .description("Weekly shop")
                .category(groceries)
                .date(LocalDate.of(2026, 7, 5))
                .build();
    }

    @Test
    void create_savesAndReturnsMappedResponse_whenCategoryExists() {
        ExpenseCreateRequest request = new ExpenseCreateRequest(new BigDecimal("42.50"), "Weekly shop", 1L, LocalDate.of(2026, 7, 5));
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(groceries));
        when(expenseRepository.save(any(Expense.class))).thenReturn(sampleExpense);

        ExpenseResponse response = expenseService.create(request);

        assertThat(response.id()).isEqualTo(10L);
        assertThat(response.amount()).isEqualByComparingTo("42.50");
        assertThat(response.category().name()).isEqualTo("Groceries");
        verify(expenseRepository, times(1)).save(any(Expense.class));
    }

    @Test
    void create_throwsCategoryNotFound_whenCategoryDoesNotExist() {
        ExpenseCreateRequest request = new ExpenseCreateRequest(new BigDecimal("10.00"), null, 99L, LocalDate.now());
        when(categoryRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> expenseService.create(request))
                .isInstanceOf(CategoryNotFoundException.class);
        verify(expenseRepository, never()).save(any());
    }

    @Test
    void findById_returnsMappedResponse_whenExpenseExists() {
        when(expenseRepository.findById(10L)).thenReturn(Optional.of(sampleExpense));

        ExpenseResponse response = expenseService.findById(10L);

        assertThat(response.id()).isEqualTo(10L);
        assertThat(response.description()).isEqualTo("Weekly shop");
    }

    @Test
    void findById_throwsNotFound_whenExpenseDoesNotExist() {
        when(expenseRepository.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> expenseService.findById(999L))
                .isInstanceOf(ExpenseNotFoundException.class)
                .hasMessageContaining("999");
    }

    @Test
    void findAll_delegatesToRepositoryWithFilterSpecAndPageable_andMapsResults() {
        Pageable pageable = PageRequest.of(0, 20);
        when(expenseRepository.findAll(any(Specification.class), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(sampleExpense), pageable, 1));

        var page = expenseService.findAll(1L, LocalDate.of(2026, 7, 1), LocalDate.of(2026, 7, 31), pageable);

        assertThat(page.getTotalElements()).isEqualTo(1);
        assertThat(page.getContent().get(0).id()).isEqualTo(10L);
        verify(expenseRepository, times(1)).findAll(any(Specification.class), eq(pageable));
    }

    @Test
    void update_appliesChangesAndReturnsUpdatedResponse_whenExpenseAndCategoryExist() {
        Category transport = Category.builder().id(2L).name("Transport").build();
        when(expenseRepository.findById(10L)).thenReturn(Optional.of(sampleExpense));
        when(categoryRepository.findById(2L)).thenReturn(Optional.of(transport));
        when(expenseRepository.save(any(Expense.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ExpenseUpdateRequest request = new ExpenseUpdateRequest(new BigDecimal("15.00"), "Bus pass", 2L, LocalDate.of(2026, 7, 8));
        ExpenseResponse response = expenseService.update(10L, request);

        assertThat(response.amount()).isEqualByComparingTo("15.00");
        assertThat(response.description()).isEqualTo("Bus pass");
        assertThat(response.category().name()).isEqualTo("Transport");
        assertThat(response.date()).isEqualTo(LocalDate.of(2026, 7, 8));
    }

    @Test
    void update_throwsNotFound_whenExpenseDoesNotExist() {
        when(expenseRepository.findById(999L)).thenReturn(Optional.empty());
        ExpenseUpdateRequest request = new ExpenseUpdateRequest(new BigDecimal("15.00"), null, 1L, LocalDate.now());

        assertThatThrownBy(() -> expenseService.update(999L, request))
                .isInstanceOf(ExpenseNotFoundException.class);
        verify(expenseRepository, never()).save(any());
    }

    @Test
    void update_throwsCategoryNotFound_whenNewCategoryDoesNotExist() {
        when(expenseRepository.findById(10L)).thenReturn(Optional.of(sampleExpense));
        when(categoryRepository.findById(99L)).thenReturn(Optional.empty());
        ExpenseUpdateRequest request = new ExpenseUpdateRequest(new BigDecimal("15.00"), null, 99L, LocalDate.now());

        assertThatThrownBy(() -> expenseService.update(10L, request))
                .isInstanceOf(CategoryNotFoundException.class);
        verify(expenseRepository, never()).save(any());
    }

    @Test
    void delete_removesExpense_whenItExists() {
        when(expenseRepository.findById(10L)).thenReturn(Optional.of(sampleExpense));

        expenseService.delete(10L);

        verify(expenseRepository, times(1)).delete(sampleExpense);
    }

    @Test
    void delete_throwsNotFound_whenExpenseDoesNotExist() {
        when(expenseRepository.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> expenseService.delete(999L))
                .isInstanceOf(ExpenseNotFoundException.class);
        verify(expenseRepository, never()).delete(any(Expense.class));
    }

    @Test
    void exportCsv_delegatesToRepositoryWithFilterSpecAndDateSort_andBuildsCsv() {
        when(expenseRepository.findAll(any(Specification.class), any(Sort.class)))
                .thenReturn(List.of(sampleExpense));

        String csv = expenseService.exportCsv(1L, LocalDate.of(2026, 7, 1), LocalDate.of(2026, 7, 31));

        assertThat(csv).startsWith("id,date,category,description,amount\r\n");
        assertThat(csv).contains("10,2026-07-05,Groceries,Weekly shop,42.50");
    }
}
