package com.red_escuela.backend.billing.reporting.domain;

import com.red_escuela.backend.shared.domain.Money;
import com.red_escuela.backend.shared.domain.NegativeMoneyAmountException;

import java.util.Objects;

public record ForecastOfferPaidFact(ForecastOffer offer, Money amount) {

    public ForecastOfferPaidFact {
        Objects.requireNonNull(offer, "offer");
        Objects.requireNonNull(amount, "amount");
        if (amount.isNegative()) {
            throw new NegativeMoneyAmountException();
        }
    }
}
