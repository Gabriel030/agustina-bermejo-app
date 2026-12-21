package com.red_escuela.backend.billing.reporting.domain;

import com.red_escuela.backend.shared.domain.Money;
import com.red_escuela.backend.shared.domain.NegativeMoneyAmountException;

import java.util.Objects;

public record ForecastPossibleFact(String stage, long people, Money monthlyFee) {

    public static final String UNPAID_REQUEST = "UNPAID_REQUEST";

    public ForecastPossibleFact {
        Objects.requireNonNull(stage, "stage");
        Objects.requireNonNull(monthlyFee, "monthlyFee");
        if (people < 0) {
            throw new IllegalArgumentException("people must not be negative");
        }
        if (monthlyFee.isNegative()) {
            throw new NegativeMoneyAmountException();
        }
    }
}
