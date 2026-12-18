package com.red_escuela.backend.crm.budget.usecase;

import com.red_escuela.backend.crm.budget.dto.DiscountBudgetResponse;

public interface ChangeDiscountBudgetLimitUseCase {

    DiscountBudgetResponse changeDiscountBudgetLimit(ChangeDiscountBudgetLimitCommand command);
}
