package com.red_escuela.backend.billing.reporting.domain;

import com.red_escuela.backend.shared.domain.Money;
import com.red_escuela.backend.shared.domain.Percentage;

import java.util.List;

public record ForecastOfferProjection(ForecastOffer offer, Money projected, Percentage share, List<ForecastMonthAmount> monthly) {

    public ForecastOfferProjection {
        monthly = List.copyOf(monthly);
    }
}
