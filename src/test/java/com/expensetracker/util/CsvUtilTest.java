package com.expensetracker.util;

import com.expensetracker.entity.Category;
import com.expensetracker.entity.Expense;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Unit tests for {@link CsvUtil}: header/row shape, row count, and RFC 4180 escaping of
 * fields containing commas, double quotes, and line breaks.
 */
class CsvUtilTest {

    @Test
    void toCsv_writesHeaderRow_evenWhenNoExpenses() {
        String csv = CsvUtil.toCsv(List.of());

        assertThat(csv).isEqualTo("id,date,category,description,amount\r\n");
    }

    @Test
    void toCsv_writesOneRowPerExpense_inSuppliedOrder() {
        Category groceries = Category.builder().id(1L).name("Groceries").build();
        Category transport = Category.builder().id(2L).name("Transport").build();

        Expense first = Expense.builder()
                .id(10L).amount(new BigDecimal("42.50")).description("Weekly shop")
                .category(groceries).date(LocalDate.of(2026, 7, 5)).build();
        Expense second = Expense.builder()
                .id(11L).amount(new BigDecimal("15.00")).description("Bus pass")
                .category(transport).date(LocalDate.of(2026, 7, 8)).build();

        String csv = CsvUtil.toCsv(List.of(first, second));
        String[] lines = csv.split("\r\n");

        assertThat(lines).hasSize(3);
        assertThat(lines[0]).isEqualTo("id,date,category,description,amount");
        assertThat(lines[1]).isEqualTo("10,2026-07-05,Groceries,Weekly shop,42.50");
        assertThat(lines[2]).isEqualTo("11,2026-07-08,Transport,Bus pass,15.00");
    }

    @Test
    void toCsv_handlesMissingDescription_asEmptyField() {
        Category groceries = Category.builder().id(1L).name("Groceries").build();
        Expense expense = Expense.builder()
                .id(1L).amount(new BigDecimal("9.99")).description(null)
                .category(groceries).date(LocalDate.of(2026, 7, 1)).build();

        String csv = CsvUtil.toCsv(List.of(expense));

        assertThat(csv).isEqualTo("id,date,category,description,amount\r\n1,2026-07-01,Groceries,,9.99\r\n");
    }

    @Test
    void escapeField_returnsFieldUnchanged_whenNoSpecialCharacters() {
        assertThat(CsvUtil.escapeField("Groceries")).isEqualTo("Groceries");
    }

    @Test
    void escapeField_quotesField_whenItContainsAComma() {
        assertThat(CsvUtil.escapeField("Milk, eggs, bread"))
                .isEqualTo("\"Milk, eggs, bread\"");
    }

    @Test
    void escapeField_quotesAndDoublesInnerQuotes_whenFieldContainsADoubleQuote() {
        assertThat(CsvUtil.escapeField("Said \"hello\" at the store"))
                .isEqualTo("\"Said \"\"hello\"\" at the store\"");
    }

    @Test
    void escapeField_quotesField_whenItContainsANewline() {
        assertThat(CsvUtil.escapeField("Line one\nLine two"))
                .isEqualTo("\"Line one\nLine two\"");
    }

    @Test
    void escapeField_quotesField_whenItContainsACarriageReturn() {
        assertThat(CsvUtil.escapeField("Line one\r\nLine two"))
                .isEqualTo("\"Line one\r\nLine two\"");
    }

    @Test
    void escapeField_quotesAndDoublesQuotes_whenFieldContainsCommaAndQuote() {
        assertThat(CsvUtil.escapeField("Cost, incl. \"tax\""))
                .isEqualTo("\"Cost, incl. \"\"tax\"\"\"");
    }

    @Test
    void escapeField_returnsEmptyString_whenFieldIsNull() {
        assertThat(CsvUtil.escapeField(null)).isEqualTo("");
    }

    @Test
    void toCsv_escapesDescriptionContainingAComma_inFullRow() {
        Category groceries = Category.builder().id(1L).name("Groceries").build();
        Expense expense = Expense.builder()
                .id(5L).amount(new BigDecimal("20.00")).description("Milk, eggs, bread")
                .category(groceries).date(LocalDate.of(2026, 7, 10)).build();

        String csv = CsvUtil.toCsv(List.of(expense));

        assertThat(csv).contains("5,2026-07-10,Groceries,\"Milk, eggs, bread\",20.00");
    }
}
