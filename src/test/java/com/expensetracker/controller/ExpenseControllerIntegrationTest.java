package com.expensetracker.controller;

import com.expensetracker.dto.request.CategoryCreateRequest;
import com.expensetracker.dto.request.ExpenseCreateRequest;
import com.expensetracker.dto.request.ExpenseUpdateRequest;
import com.expensetracker.repository.CategoryRepository;
import com.expensetracker.repository.ExpenseRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Full-stack integration tests for the /api/expenses endpoints, hitting a real
 * (in-memory H2) database through the whole controller -> service -> repository stack
 * via MockMvc.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ExpenseControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private ExpenseRepository expenseRepository;

    private Long groceriesId;
    private Long transportId;

    @BeforeEach
    void setUp() throws Exception {
        expenseRepository.deleteAll();
        categoryRepository.deleteAll();
        groceriesId = createCategoryViaApi("Groceries");
        transportId = createCategoryViaApi("Transport");
    }

    @Test
    void createExpense_returns201AndCreatedExpense_whenRequestIsValid() throws Exception {
        ExpenseCreateRequest request = new ExpenseCreateRequest(new BigDecimal("42.50"), "Weekly shop", groceriesId, LocalDate.of(2026, 7, 5));

        mockMvc.perform(post("/api/expenses")
                        .contentType("application/json")
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").exists())
                .andExpect(jsonPath("$.amount").value(42.50))
                .andExpect(jsonPath("$.category.id").value(groceriesId))
                .andExpect(jsonPath("$.category.name").value("Groceries"))
                .andExpect(jsonPath("$.date").value("2026-07-05"))
                .andExpect(jsonPath("$.createdAt").exists());
    }

    @Test
    void createExpense_returns400_whenAmountIsZeroOrNegative() throws Exception {
        ExpenseCreateRequest request = new ExpenseCreateRequest(new BigDecimal("0"), "Bad amount", groceriesId, LocalDate.of(2026, 7, 5));

        mockMvc.perform(post("/api/expenses")
                        .contentType("application/json")
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors[?(@.field == 'amount')]").exists());
    }

    @Test
    void createExpense_returns400_whenDateIsMissing() throws Exception {
        String json = """
                {
                  "amount": 10.00,
                  "categoryId": %d
                }
                """.formatted(groceriesId);

        mockMvc.perform(post("/api/expenses")
                        .contentType("application/json")
                        .content(json))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors[?(@.field == 'date')]").exists());
    }

    @Test
    void createExpense_returns404_whenCategoryDoesNotExist() throws Exception {
        ExpenseCreateRequest request = new ExpenseCreateRequest(new BigDecimal("10.00"), null, 999999L, LocalDate.now());

        mockMvc.perform(post("/api/expenses")
                        .contentType("application/json")
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isNotFound());
    }

    @Test
    void getExpense_returns404_whenExpenseDoesNotExist() throws Exception {
        mockMvc.perform(get("/api/expenses/{id}", 999999))
                .andExpect(status().isNotFound());
    }

    @Test
    void updateExpense_returns200_whenRequestIsValid() throws Exception {
        Long id = createExpenseViaApi(new BigDecimal("42.50"), "Weekly shop", groceriesId, LocalDate.of(2026, 7, 5));

        ExpenseUpdateRequest update = new ExpenseUpdateRequest(new BigDecimal("50.00"), "Updated shop", transportId, LocalDate.of(2026, 7, 6));

        mockMvc.perform(put("/api/expenses/{id}", id)
                        .contentType("application/json")
                        .content(objectMapper.writeValueAsString(update)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.amount").value(50.00))
                .andExpect(jsonPath("$.category.name").value("Transport"))
                .andExpect(jsonPath("$.date").value("2026-07-06"));
    }

    @Test
    void updateExpense_returns404_whenExpenseDoesNotExist() throws Exception {
        ExpenseUpdateRequest update = new ExpenseUpdateRequest(new BigDecimal("50.00"), null, groceriesId, LocalDate.now());

        mockMvc.perform(put("/api/expenses/{id}", 999999)
                        .contentType("application/json")
                        .content(objectMapper.writeValueAsString(update)))
                .andExpect(status().isNotFound());
    }

    @Test
    void deleteExpense_returns204_thenSubsequentGetReturns404() throws Exception {
        Long id = createExpenseViaApi(new BigDecimal("10.00"), null, groceriesId, LocalDate.now());

        mockMvc.perform(delete("/api/expenses/{id}", id))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/expenses/{id}", id))
                .andExpect(status().isNotFound());
    }

    @Test
    void deleteExpense_returns404_whenExpenseDoesNotExist() throws Exception {
        mockMvc.perform(delete("/api/expenses/{id}", 999999))
                .andExpect(status().isNotFound());
    }

    @Test
    void listExpenses_filtersByCategoryAndDateRange() throws Exception {
        createExpenseViaApi(new BigDecimal("20.00"), "In range, groceries", groceriesId, LocalDate.of(2026, 7, 10));
        createExpenseViaApi(new BigDecimal("30.00"), "Out of range, groceries", groceriesId, LocalDate.of(2026, 8, 1));
        createExpenseViaApi(new BigDecimal("15.00"), "In range, transport", transportId, LocalDate.of(2026, 7, 15));

        mockMvc.perform(get("/api/expenses")
                        .param("categoryId", String.valueOf(groceriesId))
                        .param("from", "2026-07-01")
                        .param("to", "2026-07-31"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].description").value("In range, groceries"));
    }

    @Test
    void listExpenses_isPaginated() throws Exception {
        createExpenseViaApi(new BigDecimal("1.00"), "e1", groceriesId, LocalDate.of(2026, 7, 1));
        createExpenseViaApi(new BigDecimal("2.00"), "e2", groceriesId, LocalDate.of(2026, 7, 2));
        createExpenseViaApi(new BigDecimal("3.00"), "e3", groceriesId, LocalDate.of(2026, 7, 3));

        mockMvc.perform(get("/api/expenses").param("page", "0").param("size", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(2))
                .andExpect(jsonPath("$.totalElements", greaterThanOrEqualTo(3)));
    }

    @Test
    void exportExpenses_returnsCsvWithCorrectHeadersAndRows() throws Exception {
        createExpenseViaApi(new BigDecimal("20.00"), "Milk, eggs, bread", groceriesId, LocalDate.of(2026, 7, 10));
        createExpenseViaApi(new BigDecimal("15.00"), "Bus pass", transportId, LocalDate.of(2026, 7, 15));

        MvcResult result = mockMvc.perform(get("/api/expenses/export"))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", "text/csv;charset=UTF-8"))
                .andExpect(header().string("Content-Disposition", "attachment; filename=\"expenses.csv\""))
                .andReturn();

        String body = result.getResponse().getContentAsString();
        String[] lines = body.split("\r\n");

        assertThat(lines[0]).isEqualTo("id,date,category,description,amount");
        assertThat(body).contains("Groceries,\"Milk, eggs, bread\",20.00");
        assertThat(body).contains("Transport,Bus pass,15.00");
        // header + 2 data rows
        assertThat(lines).hasSize(3);
    }

    @Test
    void exportExpenses_appliesCategoryAndDateFilters() throws Exception {
        createExpenseViaApi(new BigDecimal("20.00"), "In range", groceriesId, LocalDate.of(2026, 7, 10));
        createExpenseViaApi(new BigDecimal("30.00"), "Out of range", groceriesId, LocalDate.of(2026, 8, 1));

        MvcResult result = mockMvc.perform(get("/api/expenses/export")
                        .param("categoryId", String.valueOf(groceriesId))
                        .param("from", "2026-07-01")
                        .param("to", "2026-07-31"))
                .andExpect(status().isOk())
                .andReturn();

        String body = result.getResponse().getContentAsString();
        assertThat(body).contains("In range");
        assertThat(body).doesNotContain("Out of range");
    }

    private Long createCategoryViaApi(String name) throws Exception {
        CategoryCreateRequest request = new CategoryCreateRequest(name, null);
        String responseBody = mockMvc.perform(post("/api/categories")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(responseBody).get("id").asLong();
    }

    private Long createExpenseViaApi(BigDecimal amount, String description, Long categoryId, LocalDate date) throws Exception {
        ExpenseCreateRequest request = new ExpenseCreateRequest(amount, description, categoryId, date);
        String responseBody = mockMvc.perform(post("/api/expenses")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(responseBody).get("id").asLong();
    }
}
