package com.red_escuela.backend.crm.budget.domain;

import java.math.BigDecimal;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public record DiscountBudgetFilter(
        Set<DiscountBudgetCategory> categories,
        Set<Integer> years,
        Set<Integer> quarters,
        BigDecimal limitFrom,
        BigDecimal limitTo) {

    public enum Column {
        CATEGORY,
        YEAR,
        QUARTER
    }

    public static DiscountBudgetFilter of(List<DiscountBudgetCategory> categories, List<Integer> years,
                                          List<Integer> quarters, BigDecimal limitFrom, BigDecimal limitTo) {
        return new DiscountBudgetFilter(distinct(categories), distinct(years), distinct(quarters), limitFrom, limitTo);
    }

    public static DiscountBudgetFilter none() {
        return new DiscountBudgetFilter(Set.of(), Set.of(), Set.of(), null, null);
    }

    public DiscountBudgetFilter without(Column column) {
        return switch (column) {
            case CATEGORY -> new DiscountBudgetFilter(Set.of(), years, quarters, limitFrom, limitTo);
            case YEAR -> new DiscountBudgetFilter(categories, Set.of(), quarters, limitFrom, limitTo);
            case QUARTER -> new DiscountBudgetFilter(categories, years, Set.of(), limitFrom, limitTo);
        };
    }

    private static <T> Set<T> distinct(List<T> values) {
        return values == null ? Set.of() : Set.copyOf(new LinkedHashSet<>(values));
    }
}
