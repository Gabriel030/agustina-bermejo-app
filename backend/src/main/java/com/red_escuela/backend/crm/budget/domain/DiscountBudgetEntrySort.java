package com.red_escuela.backend.crm.budget.domain;

import com.red_escuela.backend.crm.budget.exception.DiscountBudgetSortInvalidException;

import java.util.Arrays;

public record DiscountBudgetEntrySort(Column column, SortDirection direction) {

    public enum Column {
        CREATED_AT("createdAt", "e.created_at"),
        TYPE("type", "e.type"),
        AMOUNT("amount", "e.amount"),
        EXCEPTION("exception", "e.is_exception");

        private final String apiName;
        private final String sql;

        Column(String apiName, String sql) {
            this.apiName = apiName;
            this.sql = sql;
        }

        public String sql() {
            return sql;
        }
    }

    public static DiscountBudgetEntrySort defaultSort() {
        return new DiscountBudgetEntrySort(Column.CREATED_AT, SortDirection.DESC);
    }

    public static DiscountBudgetEntrySort parse(String raw) {
        if (raw == null || raw.isBlank()) {
            return defaultSort();
        }
        String[] parts = raw.split(",", -1);
        if (parts.length > 2) {
            throw new DiscountBudgetSortInvalidException(raw);
        }
        Column column = Arrays.stream(Column.values()).filter(candidate -> candidate.apiName.equals(parts[0].trim()))
                .findFirst().orElseThrow(() -> new DiscountBudgetSortInvalidException(raw));
        SortDirection direction = parts.length == 1 ? SortDirection.ASC : SortDirection.parse(parts[1].trim());
        if (direction == null) {
            throw new DiscountBudgetSortInvalidException(raw);
        }
        return new DiscountBudgetEntrySort(column, direction);
    }
}
