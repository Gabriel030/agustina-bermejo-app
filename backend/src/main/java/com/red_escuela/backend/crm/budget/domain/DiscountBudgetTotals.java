package com.red_escuela.backend.crm.budget.domain;

import com.red_escuela.backend.shared.domain.Money;

public record DiscountBudgetTotals(Money limit, Money reserved, Money consumed, Money exceeded, Money exceptionHeld) {

    public Money remaining() {
        return limit.minus(reserved).minus(consumed);
    }

    public Money committed() {
        return reserved.plus(consumed);
    }
}
