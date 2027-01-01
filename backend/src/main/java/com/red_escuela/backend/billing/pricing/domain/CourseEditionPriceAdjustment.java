package com.red_escuela.backend.billing.pricing.domain;

import com.red_escuela.backend.shared.domain.NonNegativeMoney;
import com.red_escuela.backend.shared.domain.Percentage;

public record CourseEditionPriceAdjustment(NonNegativeMoney fixedAmount, Percentage increase) {

    public CourseEditionPriceAdjustment {
        if ((fixedAmount == null) == (increase == null)) {
            throw new IllegalArgumentException("A course edition price adjustment carries either a fixed amount or an increase");
        }
    }

    public NonNegativeMoney newAmountFor(NonNegativeMoney currentAmount) {
        if (fixedAmount != null) {
            return fixedAmount;
        }
        return currentAmount == null ? null : currentAmount.plus(currentAmount.times(increase));
    }
}
