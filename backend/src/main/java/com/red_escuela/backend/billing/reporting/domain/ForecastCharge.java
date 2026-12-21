package com.red_escuela.backend.billing.reporting.domain;

import com.red_escuela.backend.shared.domain.Money;
import com.red_escuela.backend.shared.domain.NegativeMoneyAmountException;

import java.time.YearMonth;
import java.util.Objects;

public record ForecastCharge(Long enrollmentId, ForecastOffer offer, YearMonth month, Money amount) {

    public ForecastCharge {
        Objects.requireNonNull(enrollmentId, "enrollmentId");
        Objects.requireNonNull(offer, "offer");
        Objects.requireNonNull(month, "month");
        Objects.requireNonNull(amount, "amount");
        if (amount.isNegative()) {
            throw new NegativeMoneyAmountException();
        }
    }
}
