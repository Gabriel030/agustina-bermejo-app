package com.red_escuela.backend.billing.reporting.domain;

import com.red_escuela.backend.shared.domain.Money;

public record ForecastPossible(String stage, long people, Money monthlyFee, Money total) {
}
