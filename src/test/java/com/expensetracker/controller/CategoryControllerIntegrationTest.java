package com.expensetracker.controller;

import com.expensetracker.dto.request.CategoryCreateRequest;
import com.expensetracker.dto.request.CategoryUpdateRequest;
import com.expensetracker.dto.request.ExpenseCreateRequest;
import com.expensetracker.repository.CategoryRepository;
import com.expensetracker.repository.ExpenseRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.notNullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Full-stack integration tests for the /api/categories endpoints, hitting a real
 * (in-memory H2) database through the whole controller -> service -> repository stack
 * via MockMvc.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class CategoryControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private ExpenseRepository expenseRepository;

    @BeforeEach
    void cleanDatabase() {
        expenseRepository.deleteAll();
        categoryRepository.deleteAll();
    }

    @Test
    void createCategory_returns201AndCreatedCategory_whenRequestIsValid() throws Exception {
        CategoryCreateRequest request = new CategoryCreateRequest("Groceries", "Supermarket purchases");

        mockMvc.perform(post("/api/categories")
                        .contentType("application/json")
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id", notNullValue()))
                .andExpect(jsonPath("$.name").value("Groceries"))
                .andExpect(jsonPath("$.description").value("Supermarket purchases"));
    }

    @Test
    void createCategory_returns400WithFieldErrors_whenNameIsMissing() throws Exception {
        String invalidJson = """
                {
                  "description": "No name provided"
                }
                """;

        mockMvc.perform(post("/api/categories")
                        .contentType("application/json")
                        .content(invalidJson))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.fieldErrors[?(@.field == 'name')]").exists());
    }

    @Test
    void createCategory_returns409_whenNameAlreadyExists() throws Exception {
        createCategoryViaApi("Groceries", null);

        CategoryCreateRequest duplicate = new CategoryCreateRequest("groceries", "Different case, same name");

        mockMvc.perform(post("/api/categories")
                        .contentType("application/json")
                        .content(objectMapper.writeValueAsString(duplicate)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));
    }

    @Test
    void listCategories_returnsAllCategories() throws Exception {
        createCategoryViaApi("Groceries", null);
        createCategoryViaApi("Transport", null);

        mockMvc.perform(get("/api/categories"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()", greaterThanOrEqualTo(2)));
    }

    @Test
    void getCategory_returnsCategory_whenItExists() throws Exception {
        Long id = createCategoryViaApi("Groceries", null);

        mockMvc.perform(get("/api/categories/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.name").value("Groceries"));
    }

    @Test
    void getCategory_returns404_whenCategoryDoesNotExist() throws Exception {
        mockMvc.perform(get("/api/categories/{id}", 999999))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void updateCategory_returns200AndUpdatedCategory_whenItExists() throws Exception {
        Long id = createCategoryViaApi("Groceries", null);

        CategoryUpdateRequest updateRequest = new CategoryUpdateRequest("Food", "Renamed category");

        mockMvc.perform(put("/api/categories/{id}", id)
                        .contentType("application/json")
                        .content(objectMapper.writeValueAsString(updateRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Food"))
                .andExpect(jsonPath("$.description").value("Renamed category"));
    }

    @Test
    void updateCategory_returns404_whenCategoryDoesNotExist() throws Exception {
        CategoryUpdateRequest updateRequest = new CategoryUpdateRequest("Food", null);

        mockMvc.perform(put("/api/categories/{id}", 999999)
                        .contentType("application/json")
                        .content(objectMapper.writeValueAsString(updateRequest)))
                .andExpect(status().isNotFound());
    }

    @Test
    void deleteCategory_returns204_whenCategoryExistsAndHasNoExpenses() throws Exception {
        Long id = createCategoryViaApi("Empty Category", null);

        mockMvc.perform(delete("/api/categories/{id}", id))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/categories/{id}", id))
                .andExpect(status().isNotFound());
    }

    @Test
    void deleteCategory_returns404_whenCategoryDoesNotExist() throws Exception {
        mockMvc.perform(delete("/api/categories/{id}", 999999))
                .andExpect(status().isNotFound());
    }

    @Test
    void deleteCategory_returns409_whenCategoryStillHasExpenses() throws Exception {
        Long categoryId = createCategoryViaApi("Has Expenses", null);
        ExpenseCreateRequest expenseRequest = new ExpenseCreateRequest(
                new BigDecimal("25.00"), "Keeps this category alive", categoryId, LocalDate.of(2026, 7, 1));
        mockMvc.perform(post("/api/expenses")
                        .contentType("application/json")
                        .content(objectMapper.writeValueAsString(expenseRequest)))
                .andExpect(status().isCreated());

        mockMvc.perform(delete("/api/categories/{id}", categoryId))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));
    }

    private Long createCategoryViaApi(String name, String description) throws Exception {
        CategoryCreateRequest request = new CategoryCreateRequest(name, description);
        String responseBody = mockMvc.perform(post("/api/categories")
                        .contentType("application/json")
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(responseBody).get("id").asLong();
    }
}
