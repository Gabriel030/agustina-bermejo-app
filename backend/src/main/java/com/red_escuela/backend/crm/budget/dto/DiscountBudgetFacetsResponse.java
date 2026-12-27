package com.red_escuela.backend.crm.budget.dto;

import com.red_escuela.backend.crm.budget.domain.DiscountBudgetLine;

import java.util.List;

public record DiscountBudgetFacetsResponse(long total, List<LineFacet> line, List<NumberFacet> year) {

    public record LineFacet(DiscountBudgetLine value, long count) {
    }

    public record NumberFacet(int value, long count) {
    }
}
