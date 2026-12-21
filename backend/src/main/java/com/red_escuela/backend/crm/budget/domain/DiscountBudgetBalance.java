package com.red_escuela.backend.crm.budget.domain;

import com.red_escuela.backend.shared.domain.Money;

public record DiscountBudgetBalance(Long budgetId, Money limit, Money remaining) {

    public boolean covers(Money cost) {
        return !cost.isGreaterThan(remaining);
    }
}
