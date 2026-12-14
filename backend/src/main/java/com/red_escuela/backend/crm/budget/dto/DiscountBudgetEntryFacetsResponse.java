package com.red_escuela.backend.crm.budget.dto;

import com.red_escuela.backend.crm.budget.domain.DiscountBudgetEntryType;

import java.util.List;

public record DiscountBudgetEntryFacetsResponse(long total, List<TypeFacet> type, List<ExceptionFacet> exception) {

    public record TypeFacet(DiscountBudgetEntryType value, long count) {
    }

    public record ExceptionFacet(boolean value, long count) {
    }
}
