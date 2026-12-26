package com.red_escuela.backend.crm.budget.domain;

import com.red_escuela.backend.shared.domain.Money;
import com.red_escuela.backend.shared.domain.Percentage;

import java.math.BigDecimal;

public record DiscountBudgetTotals(Money limit, Money reserved, Money consumed, Money exceeded, Money exceptionHeld) {

    private static final Percentage WARNING_THRESHOLD = Percentage.ofPoints(new BigDecimal("80"));

    public Money remaining() {
        return limit.minus(reserved).minus(consumed);
    }

    public Money committed() {
        return reserved.plus(consumed);
    }

    public DiscountBudgetUsageLevel usageLevel() {
        Money used = committed().plus(exceeded);
        if (!limit.isGreaterThan(used)) {
            return DiscountBudgetUsageLevel.CEILING_REACHED;
        }
        if (!limit.times(WARNING_THRESHOLD).isGreaterThan(used)) {
            return DiscountBudgetUsageLevel.WARNING;
        }
        return DiscountBudgetUsageLevel.NORMAL;
    }
}
