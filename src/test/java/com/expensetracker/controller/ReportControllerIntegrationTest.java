package com.expensetracker.controller;

import com.expensetracker.dto.request.CategoryCreateRequest;
import com.expensetracker.dto.request.ExpenseCreateRequest;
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

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Full-stack integration tests for GET /api/reports/monthly, hitting a real (in-memory
 * H2) database through the whole controller -> service -> repository stack via MockMvc.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ReportControllerIntegrationTest {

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
    void monthlyReport_returnsCorrectTotalsAndBreakdown_forMonthWithExpenses() throws Exception {
        createExpenseViaApi(new BigDecimal("20.00"), groceriesId, LocalDate.of(2026, 7, 3));
        createExpenseViaApi(new BigDecimal("30.00"), groceriesId, LocalDate.of(2026, 7, 10));
        createExpenseViaApi(new BigDecimal("100.00"), transportId, LocalDate.of(2026, 7, 20));
        // Different month -- must not be included.
        createExpenseViaApi(new BigDecimal("999.00"), groceriesId, LocalDate.of(2026, 8, 1));

        mockMvc.perform(get("/api/reports/monthly").param("year", "2026").param("month", "7"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.year").value(2026))
                .andExpect(jsonPath("$.month").value(7))
                .andExpect(jsonPath("$.totalAmount").value(150.00))
                .andExpect(jsonPath("$.totalCount").value(3))
                .andExpect(jsonPath("$.breakdown.length()").value(2))
                .andExpect(jsonPath("$.breakdown[0].categoryName").value("Transport"))
                .andExpect(jsonPath("$.breakdown[0].subtotal").value(100.00))
                .andExpect(jsonPath("$.breakdown[0].count").value(1))
                .andExpect(jsonPath("$.breakdown[1].categoryName").value("Groceries"))
                .andExpect(jsonPath("$.breakdown[1].subtotal").value(50.00))
                .andExpect(jsonPath("$.breakdown[1].count").value(2));
    }

    @Test
    void monthlyReport_returnsZeroesAndEmptyBreakdown_forMonthWithNoExpenses() throws Exception {
        mockMvc.perform(get("/api/reports/monthly").param("year", "2020").param("month", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalAmount").value(0))
                .andExpect(jsonPath("$.totalCount").value(0))
                .andExpect(jsonPath("$.breakdown.length()").value(0));
    }

    @Test
    void monthlyReport_returns400_whenYearIsMissing() throws Exception {
        mockMvc.perform(get("/api/reports/monthly").param("month", "7"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void monthlyReport_returns400_whenMonthIsMissing() throws Exception {
        mockMvc.perform(get("/api/reports/monthly").param("year", "2026"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void monthlyReport_returns400_whenMonthIsOutOfRange() throws Exception {
        mockMvc.perform(get("/api/reports/monthly").param("year", "2026").param("month", "13"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        mockMvc.perform(get("/api/reports/monthly").param("year", "2026").param("month", "0"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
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

    private void createExpenseViaApi(BigDecimal amount, Long categoryId, LocalDate date) throws Exception {
        ExpenseCreateRequest request = new ExpenseCreateRequest(amount, null, categoryId, date);
        mockMvc.perform(post("/api/expenses")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated());
    }
}
