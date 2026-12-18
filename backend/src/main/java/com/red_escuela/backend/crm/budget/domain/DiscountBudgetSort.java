package com.red_escuela.backend.crm.budget.domain;

import com.red_escuela.backend.crm.budget.exception.DiscountBudgetSortInvalidException;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

public record DiscountBudgetSort(Column column, SortDirection direction) {

    public enum Column {
        CATEGORY("category", "b.category"),
        PERIOD("period", "b.period_year", "b.period_quarter"),
        LIMIT("limit", "b.limit_amount"),
        RESERVED("reserved", "coalesce(t.reserved, 0)"),
        CONSUMED("consumed", "coalesce(t.consumed, 0)"),
        REMAINING("remaining", "(b.limit_amount - coalesce(t.reserved, 0) - coalesce(t.consumed, 0))"),
        EXCEEDED("exceeded", "coalesce(t.exceeded, 0)"),
        CREATED_AT("createdAt", "b.created_at");

        private final String apiName;
        private final List<String> expressions;

        Column(String apiName, String... expressions) {
            this.apiName = apiName;
            this.expressions = List.of(expressions);
        }

        public String orderBy(SortDirection direction) {
            return expressions.stream().map(expression -> expression + " " + direction.sql())
                    .collect(Collectors.joining(", "));
        }
    }

    public static DiscountBudgetSort defaultSort() {
        return new DiscountBudgetSort(Column.PERIOD, SortDirection.DESC);
    }

    public static DiscountBudgetSort parse(String raw) {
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
        return new DiscountBudgetSort(column, direction);
    }
}
