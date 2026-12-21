package com.red_escuela.backend.shared.module;

import com.red_escuela.backend.shared.domain.Money;
import com.red_escuela.backend.shared.domain.Percentage;

import java.util.Optional;

public record DiscountTerms(Optional<Percentage> percentage, Optional<Money> amount) {

    public DiscountTerms {
        if (percentage.isPresent() == amount.isPresent()) {
            throw new IllegalArgumentException("Exactly one of percentage or amount is required");
        }
    }

    public static DiscountTerms ofPercentage(Percentage percentage) {
        return new DiscountTerms(Optional.of(percentage), Optional.empty());
    }

    public static DiscountTerms ofAmount(Money amount) {
        return new DiscountTerms(Optional.empty(), Optional.of(amount));
    }
}
