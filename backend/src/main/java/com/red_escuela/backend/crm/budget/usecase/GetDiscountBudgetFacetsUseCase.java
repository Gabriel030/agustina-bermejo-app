package com.red_escuela.backend.crm.budget.usecase;

import com.red_escuela.backend.crm.budget.domain.DiscountBudgetFilter;
import com.red_escuela.backend.crm.budget.dto.DiscountBudgetFacetsResponse;

public interface GetDiscountBudgetFacetsUseCase {

    DiscountBudgetFacetsResponse getDiscountBudgetFacets(DiscountBudgetFilter filter);
}
