package com.red_escuela.backend.crm.budget.usecase;

import com.red_escuela.backend.crm.budget.dto.DiscountBudgetEntryFacetsResponse;
import com.red_escuela.backend.crm.budget.specialist.DiscountBudgetReader;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class GetDiscountBudgetEntryFacetsService implements GetDiscountBudgetEntryFacetsUseCase {

    private final DiscountBudgetReader reader;

    public GetDiscountBudgetEntryFacetsService(DiscountBudgetReader reader) {
        this.reader = reader;
    }

    @Override
    public DiscountBudgetEntryFacetsResponse getDiscountBudgetEntryFacets(GetDiscountBudgetEntryFacetsCommand command) {
        return reader.entryFacets(command.budgetId(), command.filter());
    }
}
