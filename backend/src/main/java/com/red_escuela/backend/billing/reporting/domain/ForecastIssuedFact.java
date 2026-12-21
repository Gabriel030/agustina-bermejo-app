package com.red_escuela.backend.billing.reporting.domain;

import com.red_escuela.backend.shared.domain.Money;
import com.red_escuela.backend.shared.domain.NegativeMoneyAmountException;

import java.time.LocalDate;
import java.util.Objects;

public record ForecastIssuedFact(LocalDate dueDate, Money pendingAmount) {

    public ForecastIssuedFact {
        Objects.requireNonNull(dueDate, "dueDate");
        Objects.requireNonNull(pendingAmount, "pendingAmount");
        if (pendingAmount.isNegative()) {
            throw new NegativeMoneyAmountException();
        }
    }
}
