package com.red_escuela.backend.billing.reporting.domain;

import com.red_escuela.backend.shared.domain.Money;

import java.time.YearMonth;

public record ForecastMonthAmount(YearMonth month, Money amount) {
}
