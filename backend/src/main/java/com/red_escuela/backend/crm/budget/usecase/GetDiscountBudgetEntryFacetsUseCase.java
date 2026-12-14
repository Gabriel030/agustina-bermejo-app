package com.red_escuela.backend.crm.budget.usecase;

import com.red_escuela.backend.crm.budget.dto.DiscountBudgetEntryFacetsResponse;

public interface GetDiscountBudgetEntryFacetsUseCase {

    DiscountBudgetEntryFacetsResponse getDiscountBudgetEntryFacets(GetDiscountBudgetEntryFacetsCommand command);
}
