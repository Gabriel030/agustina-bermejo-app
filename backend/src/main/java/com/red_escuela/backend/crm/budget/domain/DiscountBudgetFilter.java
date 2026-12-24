package com.red_escuela.backend.crm.budget.domain;

import java.math.BigDecimal;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public record DiscountBudgetFilter(
        Set<DiscountBudgetLine> lines,
        Set<Integer> years,
        BigDecimal limitFrom,
        BigDecimal limitTo) {

    public enum Column {
        LINE,
        YEAR
    }

    public static DiscountBudgetFilter of(List<DiscountBudgetLine> lines, List<Integer> years, BigDecimal limitFrom,
                                          BigDecimal limitTo) {
        return new DiscountBudgetFilter(distinct(lines), distinct(years), limitFrom, limitTo);
    }

    public static DiscountBudgetFilter none() {
        return new DiscountBudgetFilter(Set.of(), Set.of(), null, null);
    }

    public DiscountBudgetFilter without(Column column) {
        return switch (column) {
            case LINE -> new DiscountBudgetFilter(Set.of(), years, limitFrom, limitTo);
            case YEAR -> new DiscountBudgetFilter(lines, Set.of(), limitFrom, limitTo);
        };
    }

    private static <T> Set<T> distinct(List<T> values) {
        return values == null ? Set.of() : Set.copyOf(new LinkedHashSet<>(values));
    }
}
