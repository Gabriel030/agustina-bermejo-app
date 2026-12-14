package com.red_escuela.backend.crm.budget.usecase;

import com.red_escuela.backend.crm.budget.domain.DiscountBudgetFilter;
import com.red_escuela.backend.crm.budget.dto.DiscountBudgetFacetsResponse;
import com.red_escuela.backend.crm.budget.specialist.DiscountBudgetReader;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class GetDiscountBudgetFacetsService implements GetDiscountBudgetFacetsUseCase {

    private final DiscountBudgetReader reader;

    public GetDiscountBudgetFacetsService(DiscountBudgetReader reader) {
        this.reader = reader;
    }

    @Override
    public DiscountBudgetFacetsResponse getDiscountBudgetFacets(DiscountBudgetFilter filter) {
        return reader.facets(filter);
    }
}
