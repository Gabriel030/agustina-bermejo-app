package com.red_escuela.backend.crm.budget.usecase;

import com.red_escuela.backend.crm.budget.dto.DiscountBudgetResponse;
import com.red_escuela.backend.crm.budget.specialist.DiscountBudgetLimitChanger;
import com.red_escuela.backend.crm.budget.specialist.DiscountBudgetReader;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class ChangeDiscountBudgetLimitService implements ChangeDiscountBudgetLimitUseCase {

    private final DiscountBudgetLimitChanger limitChanger;
    private final DiscountBudgetReader reader;

    public ChangeDiscountBudgetLimitService(DiscountBudgetLimitChanger limitChanger, DiscountBudgetReader reader) {
        this.limitChanger = limitChanger;
        this.reader = reader;
    }

    @Override
    public DiscountBudgetResponse changeDiscountBudgetLimit(ChangeDiscountBudgetLimitCommand command) {
        limitChanger.change(command.budgetId(), command.limit(), command.version());
        return reader.get(command.budgetId());
    }
}
