package com.expensetracker.service;

import com.expensetracker.dto.request.CategoryCreateRequest;
import com.expensetracker.dto.request.CategoryUpdateRequest;
import com.expensetracker.dto.response.CategoryResponse;
import com.expensetracker.entity.Category;
import com.expensetracker.exception.CategoryHasExpensesException;
import com.expensetracker.exception.CategoryNotFoundException;
import com.expensetracker.exception.DuplicateCategoryNameException;
import com.expensetracker.mapper.CategoryMapper;
import com.expensetracker.repository.CategoryRepository;
import com.expensetracker.repository.ExpenseRepository;
import com.expensetracker.service.impl.CategoryServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Unit tests for {@link CategoryServiceImpl}, using Mockito to isolate the service from
 * the repository/persistence layer entirely.
 */
@ExtendWith(MockitoExtension.class)
class CategoryServiceImplTest {

    @Mock
    private CategoryRepository categoryRepository;

    @Mock
    private ExpenseRepository expenseRepository;

    private final CategoryMapper categoryMapper = new CategoryMapper();

    private CategoryServiceImpl categoryService;

    private Category sampleCategory;

    @BeforeEach
    void setUp() {
        categoryService = new CategoryServiceImpl(categoryRepository, expenseRepository, categoryMapper);
        sampleCategory = Category.builder()
                .id(1L)
                .name("Groceries")
                .description("Supermarket purchases")
                .build();
    }

    @Test
    void create_savesAndReturnsMappedResponse_whenNameIsUnique() {
        CategoryCreateRequest request = new CategoryCreateRequest("Groceries", "Supermarket purchases");
        when(categoryRepository.existsByNameIgnoreCase("Groceries")).thenReturn(false);
        when(categoryRepository.save(any(Category.class))).thenReturn(sampleCategory);

        CategoryResponse response = categoryService.create(request);

        assertThat(response.id()).isEqualTo(1L);
        assertThat(response.name()).isEqualTo("Groceries");
        verify(categoryRepository, times(1)).save(any(Category.class));
    }

    @Test
    void create_throwsDuplicateName_whenNameAlreadyExists() {
        CategoryCreateRequest request = new CategoryCreateRequest("Groceries", null);
        when(categoryRepository.existsByNameIgnoreCase("Groceries")).thenReturn(true);

        assertThatThrownBy(() -> categoryService.create(request))
                .isInstanceOf(DuplicateCategoryNameException.class);
        verify(categoryRepository, never()).save(any());
    }

    @Test
    void findAll_returnsAllMappedCategories() {
        when(categoryRepository.findAll()).thenReturn(List.of(sampleCategory));

        List<CategoryResponse> result = categoryService.findAll();

        assertThat(result).hasSize(1);
        assertThat(result.get(0).name()).isEqualTo("Groceries");
    }

    @Test
    void findById_returnsMappedResponse_whenCategoryExists() {
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(sampleCategory));

        CategoryResponse response = categoryService.findById(1L);

        assertThat(response.id()).isEqualTo(1L);
        assertThat(response.name()).isEqualTo("Groceries");
    }

    @Test
    void findById_throwsNotFound_whenCategoryDoesNotExist() {
        when(categoryRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> categoryService.findById(99L))
                .isInstanceOf(CategoryNotFoundException.class)
                .hasMessageContaining("99");
    }

    @Test
    void update_appliesChangesAndReturnsUpdatedResponse_whenCategoryExistsAndNameIsFree() {
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(sampleCategory));
        when(categoryRepository.existsByNameIgnoreCaseAndIdNot("Food", 1L)).thenReturn(false);
        when(categoryRepository.save(any(Category.class))).thenAnswer(invocation -> invocation.getArgument(0));

        CategoryUpdateRequest request = new CategoryUpdateRequest("Food", "Updated description");
        CategoryResponse response = categoryService.update(1L, request);

        assertThat(response.name()).isEqualTo("Food");
        assertThat(response.description()).isEqualTo("Updated description");
    }

    @Test
    void update_throwsNotFound_whenCategoryDoesNotExist() {
        when(categoryRepository.findById(99L)).thenReturn(Optional.empty());
        CategoryUpdateRequest request = new CategoryUpdateRequest("Food", null);

        assertThatThrownBy(() -> categoryService.update(99L, request))
                .isInstanceOf(CategoryNotFoundException.class);
        verify(categoryRepository, never()).save(any());
    }

    @Test
    void update_throwsDuplicateName_whenAnotherCategoryAlreadyUsesNewName() {
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(sampleCategory));
        when(categoryRepository.existsByNameIgnoreCaseAndIdNot("Transport", 1L)).thenReturn(true);

        CategoryUpdateRequest request = new CategoryUpdateRequest("Transport", null);

        assertThatThrownBy(() -> categoryService.update(1L, request))
                .isInstanceOf(DuplicateCategoryNameException.class);
        verify(categoryRepository, never()).save(any());
    }

    @Test
    void delete_removesCategory_whenCategoryExistsAndHasNoExpenses() {
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(sampleCategory));
        when(expenseRepository.existsByCategoryId(1L)).thenReturn(false);

        categoryService.delete(1L);

        verify(categoryRepository, times(1)).delete(sampleCategory);
    }

    @Test
    void delete_throwsCategoryHasExpenses_whenCategoryStillHasExpenses() {
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(sampleCategory));
        when(expenseRepository.existsByCategoryId(1L)).thenReturn(true);

        assertThatThrownBy(() -> categoryService.delete(1L))
                .isInstanceOf(CategoryHasExpensesException.class);
        verify(categoryRepository, never()).delete(any());
    }

    @Test
    void delete_throwsNotFound_whenCategoryDoesNotExist() {
        when(categoryRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> categoryService.delete(99L))
                .isInstanceOf(CategoryNotFoundException.class);
        verify(categoryRepository, never()).delete(any());
    }
}
