package com.red_escuela.backend.billing.reporting.domain;

import com.red_escuela.backend.shared.domain.Money;
import com.red_escuela.backend.shared.domain.NegativeMoneyAmountException;

import java.time.YearMonth;
import java.util.Objects;

public record ForecastPaidFact(YearMonth month, Money amount) {

    public ForecastPaidFact {
        Objects.requireNonNull(month, "month");
        Objects.requireNonNull(amount, "amount");
        if (amount.isNegative()) {
            throw new NegativeMoneyAmountException();
        }
    }
}
