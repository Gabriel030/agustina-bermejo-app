package com.red_escuela.backend.crm.budget.usecase;

import com.red_escuela.backend.crm.budget.dto.DiscountBudgetResponse;
import com.red_escuela.backend.crm.budget.specialist.DiscountBudgetReader;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class GetDiscountBudgetService implements GetDiscountBudgetUseCase {

    private final DiscountBudgetReader reader;

    public GetDiscountBudgetService(DiscountBudgetReader reader) {
        this.reader = reader;
    }

    @Override
    public DiscountBudgetResponse getDiscountBudget(Long budgetId) {
        return reader.get(budgetId);
    }
}
