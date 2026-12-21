package com.red_escuela.backend.crm.offer.domain;

import com.red_escuela.backend.crm.budget.domain.DiscountBudgetCategory;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public record DiscountOfferFilter(
        String query,
        Long studentId,
        Set<DiscountBudgetCategory> categories,
        Set<DiscountOfferStatus> statuses,
        Boolean overBudget,
        Set<Long> requestedByPersonIds,
        BigDecimal costFrom,
        BigDecimal costTo,
        LocalDate requestedFrom,
        LocalDate requestedTo) {

    public enum Column {
        CATEGORY,
        STATUS,
        OVER_BUDGET,
        REQUESTED_BY
    }

    public static DiscountOfferFilter of(String query, Long studentId, List<DiscountBudgetCategory> categories,
                                         List<DiscountOfferStatus> statuses, Boolean overBudget, List<Long> requestedByPersonIds,
                                         BigDecimal costFrom, BigDecimal costTo, LocalDate requestedFrom, LocalDate requestedTo) {
        return new DiscountOfferFilter(query, studentId, distinct(categories), distinct(statuses), overBudget,
                distinct(requestedByPersonIds), costFrom, costTo, requestedFrom, requestedTo);
    }

    public DiscountOfferFilter without(Column column) {
        return switch (column) {
            case CATEGORY -> new DiscountOfferFilter(query, studentId, Set.of(), statuses, overBudget, requestedByPersonIds,
                    costFrom, costTo, requestedFrom, requestedTo);
            case STATUS -> new DiscountOfferFilter(query, studentId, categories, Set.of(), overBudget, requestedByPersonIds,
                    costFrom, costTo, requestedFrom, requestedTo);
            case OVER_BUDGET -> new DiscountOfferFilter(query, studentId, categories, statuses, null, requestedByPersonIds,
                    costFrom, costTo, requestedFrom, requestedTo);
            case REQUESTED_BY -> new DiscountOfferFilter(query, studentId, categories, statuses, overBudget, Set.of(),
                    costFrom, costTo, requestedFrom, requestedTo);
        };
    }

    private static <T> Set<T> distinct(List<T> values) {
        return values == null ? Set.of() : Set.copyOf(new LinkedHashSet<>(values));
    }
}
