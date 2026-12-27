package com.red_escuela.backend.billing.reporting.domain;

import com.red_escuela.backend.shared.domain.Money;

import java.util.Objects;

public record ForecastDeviation(int closedMonths, Money expected, Money collected) {

    public ForecastDeviation {
        Objects.requireNonNull(expected, "expected");
        Objects.requireNonNull(collected, "collected");
        if (closedMonths < 1) {
            throw new IllegalArgumentException("closedMonths must be at least 1");
        }
    }

    public Money difference() {
        return collected.minus(expected);
    }
}
