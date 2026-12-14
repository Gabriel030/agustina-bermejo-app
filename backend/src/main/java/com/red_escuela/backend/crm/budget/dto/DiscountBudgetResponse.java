package com.red_escuela.backend.crm.budget.dto;

import com.red_escuela.backend.crm.budget.domain.DiscountBudgetCategory;
import com.red_escuela.backend.crm.budget.domain.DiscountBudgetTotals;
import com.red_escuela.backend.shared.domain.Money;

import java.time.LocalDate;
import java.time.LocalDateTime;

public record DiscountBudgetResponse(
        Long id,
        DiscountBudgetCategory category,
        int year,
        int quarter,
        LocalDate periodStart,
        LocalDate periodEnd,
        Money limit,
        Money reserved,
        Money consumed,
        Money exceeded,
        Money remaining,
        long version,
        Long createdByPersonId,
        String createdByName,
        LocalDateTime createdAt) {

    public static DiscountBudgetResponse of(Long id, DiscountBudgetCategory category, int year, int quarter,
                                            LocalDate periodStart, LocalDate periodEnd, DiscountBudgetTotals totals,
                                            long version, Long createdByPersonId, String createdByName,
                                            LocalDateTime createdAt) {
        return new DiscountBudgetResponse(id, category, year, quarter, periodStart, periodEnd, totals.limit(),
                totals.reserved(), totals.consumed(), totals.exceeded(), totals.remaining(), version, createdByPersonId,
                createdByName, createdAt);
    }
}
