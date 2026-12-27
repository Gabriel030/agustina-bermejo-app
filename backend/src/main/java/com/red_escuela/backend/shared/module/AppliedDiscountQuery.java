package com.red_escuela.backend.shared.module;

import com.red_escuela.backend.shared.domain.Currency;

import java.time.LocalDate;
import java.util.Objects;

public record AppliedDiscountQuery(LocalDate periodStart, LocalDate periodEnd, Currency currency) {

    public AppliedDiscountQuery {
        Objects.requireNonNull(periodStart, "periodStart");
        Objects.requireNonNull(periodEnd, "periodEnd");
        Objects.requireNonNull(currency, "currency");
    }
}
