package com.red_escuela.backend.crm.budget.usecase;

import com.red_escuela.backend.shared.domain.Money;

public record ChangeDiscountBudgetLimitCommand(Long budgetId, Money limit, long version) {
}
