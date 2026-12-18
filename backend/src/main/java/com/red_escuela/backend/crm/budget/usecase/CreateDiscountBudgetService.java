package com.red_escuela.backend.crm.budget.usecase;

import com.red_escuela.backend.crm.budget.domain.DiscountBudgetPeriod;
import com.red_escuela.backend.crm.budget.dto.DiscountBudgetResponse;
import com.red_escuela.backend.crm.budget.specialist.DiscountBudgetCreator;
import com.red_escuela.backend.crm.budget.specialist.DiscountBudgetReader;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class CreateDiscountBudgetService implements CreateDiscountBudgetUseCase {

    private final DiscountBudgetCreator creator;
    private final DiscountBudgetReader reader;

    public CreateDiscountBudgetService(DiscountBudgetCreator creator, DiscountBudgetReader reader) {
        this.creator = creator;
        this.reader = reader;
    }

    @Override
    public DiscountBudgetResponse createDiscountBudget(CreateDiscountBudgetCommand command) {
        Long budgetId = creator.create(command.category(), new DiscountBudgetPeriod(command.year(), command.quarter()),
                command.limit());
        return reader.get(budgetId);
    }
}
