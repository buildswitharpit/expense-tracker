package com.expensetracker.util;

import com.expensetracker.entity.Expense;

import java.util.List;

/**
 * Small hand-rolled CSV writer for the expense export endpoint. No CSV library
 * dependency is pulled in for this -- the format needed (a handful of flat columns) is
 * simple enough that a manual {@link StringBuilder} writer with correct RFC 4180
 * escaping is easier to reason about (and test) than adding a new dependency.
 */
public final class CsvUtil {

    private static final String[] HEADERS = {"id", "date", "category", "description", "amount"};
    private static final String LINE_SEPARATOR = "\r\n";

    private CsvUtil() {
    }

    /**
     * Builds the full CSV document (header row + one row per expense) for the given
     * expenses. Rows are written in the order the list is supplied in.
     */
    public static String toCsv(List<Expense> expenses) {
        StringBuilder csv = new StringBuilder();
        csv.append(String.join(",", HEADERS)).append(LINE_SEPARATOR);

        for (Expense expense : expenses) {
            String id = String.valueOf(expense.getId());
            String date = String.valueOf(expense.getDate());
            String categoryName = expense.getCategory() != null ? expense.getCategory().getName() : "";
            String description = expense.getDescription() != null ? expense.getDescription() : "";
            String amount = expense.getAmount() != null ? expense.getAmount().toPlainString() : "";

            csv.append(escapeField(id)).append(',')
                    .append(escapeField(date)).append(',')
                    .append(escapeField(categoryName)).append(',')
                    .append(escapeField(description)).append(',')
                    .append(escapeField(amount))
                    .append(LINE_SEPARATOR);
        }

        return csv.toString();
    }

    /**
     * Escapes a single CSV field per RFC 4180: a field is wrapped in double quotes if it
     * contains a comma, a double quote, or a line break (CR and/or LF), and any double
     * quote already inside the field is doubled.
     */
    static String escapeField(String field) {
        if (field == null) {
            return "";
        }
        boolean needsQuoting = field.contains(",") || field.contains("\"")
                || field.contains("\n") || field.contains("\r");
        if (!needsQuoting) {
            return field;
        }
        String escaped = field.replace("\"", "\"\"");
        return "\"" + escaped + "\"";
    }
}
