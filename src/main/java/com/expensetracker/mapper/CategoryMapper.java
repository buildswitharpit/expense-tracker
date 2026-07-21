package com.expensetracker.mapper;

import com.expensetracker.dto.request.CategoryCreateRequest;
import com.expensetracker.dto.request.CategoryUpdateRequest;
import com.expensetracker.dto.response.CategoryResponse;
import com.expensetracker.entity.Category;
import org.springframework.stereotype.Component;

/**
 * Explicit, hand-written mapping between {@link Category} entities and their DTO
 * representations. Kept deliberately simple (no MapStruct) so the mapping logic is
 * easy to read and step through.
 */
@Component
public class CategoryMapper {

    public Category toEntity(CategoryCreateRequest request) {
        return Category.builder()
                .name(request.name())
                .description(request.description())
                .build();
    }

    /**
     * Applies a full-update request onto an existing managed entity in place.
     */
    public void applyUpdate(Category category, CategoryUpdateRequest request) {
        category.setName(request.name());
        category.setDescription(request.description());
    }

    public CategoryResponse toResponse(Category category) {
        return new CategoryResponse(category.getId(), category.getName(), category.getDescription());
    }
}
