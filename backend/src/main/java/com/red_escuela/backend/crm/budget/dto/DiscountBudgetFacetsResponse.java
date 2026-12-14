package com.red_escuela.backend.crm.budget.dto;

import com.red_escuela.backend.crm.budget.domain.DiscountBudgetCategory;

import java.util.List;

public record DiscountBudgetFacetsResponse(long total, List<CategoryFacet> category, List<NumberFacet> year,
                                           List<NumberFacet> quarter) {

    public record CategoryFacet(DiscountBudgetCategory value, long count) {
    }

    public record NumberFacet(int value, long count) {
    }
}
