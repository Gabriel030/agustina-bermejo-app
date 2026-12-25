package com.red_escuela.backend.crm.budget.dto;

import com.red_escuela.backend.crm.budget.domain.DiscountBudgetLine;
import com.red_escuela.backend.crm.budget.domain.DiscountBudgetTotals;
import com.red_escuela.backend.crm.budget.domain.DiscountBudgetUsageLevel;
import com.red_escuela.backend.crm.budget.domain.DiscountRates;
import com.red_escuela.backend.shared.domain.Money;
import com.red_escuela.backend.shared.domain.Percentage;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDate;
import java.time.LocalDateTime;

public record DiscountBudgetResponse(
        Long id,
        DiscountBudgetLine line,
        int year,
        LocalDate periodStart,
        LocalDate periodEnd,
        Money limit,
        Money reserved,
        Money consumed,
        Money exceeded,
        Money remaining,
        DiscountBudgetUsageLevel usageLevel,
        @Schema(nullable = true, requiredMode = Schema.RequiredMode.NOT_REQUIRED) Percentage discountRate,
        @Schema(nullable = true, requiredMode = Schema.RequiredMode.NOT_REQUIRED) Percentage totalDiscountRate,
        long version,
        Long createdByPersonId,
        String createdByName,
        LocalDateTime createdAt) {

    public static DiscountBudgetResponse of(Long id, DiscountBudgetLine line, int year,
                                            LocalDate periodStart, LocalDate periodEnd, DiscountBudgetTotals totals,
                                            long version, Long createdByPersonId, String createdByName,
                                            LocalDateTime createdAt, DiscountRates rates) {
        return new DiscountBudgetResponse(id, line, year, periodStart, periodEnd, totals.limit(),
                totals.reserved(), totals.consumed(), totals.exceeded(), totals.remaining(), totals.usageLevel(),
                rates.forLine(line).orElse(null), rates.total().orElse(null), version, createdByPersonId,
                createdByName, createdAt);
    }
}
