package com.red_escuela.backend.billing.reporting.domain;

import com.red_escuela.backend.shared.domain.Money;

import java.time.YearMonth;
import java.util.Objects;
import java.util.Optional;

public record ForecastEndings(long people, Money monthlyAmount, Optional<YearMonth> firstMonth) {

    public ForecastEndings {
        Objects.requireNonNull(monthlyAmount, "monthlyAmount");
        Objects.requireNonNull(firstMonth, "firstMonth");
    }
}
