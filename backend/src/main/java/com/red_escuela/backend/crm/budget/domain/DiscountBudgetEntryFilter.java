package com.red_escuela.backend.crm.budget.domain;

import java.time.LocalDate;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public record DiscountBudgetEntryFilter(
        Set<DiscountBudgetEntryType> types,
        Boolean exception,
        String reason,
        LocalDate createdFrom,
        LocalDate createdTo) {

    public enum Column {
        TYPE,
        EXCEPTION
    }

    public static DiscountBudgetEntryFilter of(List<DiscountBudgetEntryType> types, Boolean exception, String reason,
                                               LocalDate createdFrom, LocalDate createdTo) {
        Set<DiscountBudgetEntryType> distinctTypes = types == null ? Set.of() : Set.copyOf(new LinkedHashSet<>(types));
        return new DiscountBudgetEntryFilter(distinctTypes, exception, reason, createdFrom, createdTo);
    }

    public static DiscountBudgetEntryFilter none() {
        return new DiscountBudgetEntryFilter(Set.of(), null, null, null, null);
    }

    public DiscountBudgetEntryFilter without(Column column) {
        return switch (column) {
            case TYPE -> new DiscountBudgetEntryFilter(Set.of(), exception, reason, createdFrom, createdTo);
            case EXCEPTION -> new DiscountBudgetEntryFilter(types, null, reason, createdFrom, createdTo);
        };
    }
}
