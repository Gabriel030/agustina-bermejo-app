package com.red_escuela.backend.crm.offer.dto;

import com.red_escuela.backend.crm.budget.domain.DiscountBudgetCategory;
import com.red_escuela.backend.crm.offer.domain.DiscountOfferStatus;

import java.util.List;

public record DiscountOfferFacetsResponse(long total, List<StatusFacet> status, List<CategoryFacet> category,
                                          List<OverBudgetFacet> overBudget, List<RequesterFacet> requestedBy) {

    public record StatusFacet(DiscountOfferStatus value, long count) {
    }

    public record CategoryFacet(DiscountBudgetCategory value, long count) {
    }

    public record OverBudgetFacet(boolean value, long count) {
    }

    public record RequesterFacet(Long personId, String name, long count) {
    }
}
