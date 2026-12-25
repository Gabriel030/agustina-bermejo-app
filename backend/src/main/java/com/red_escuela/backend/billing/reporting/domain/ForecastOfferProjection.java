package com.red_escuela.backend.billing.reporting.domain;

import com.red_escuela.backend.shared.domain.Money;
import com.red_escuela.backend.shared.domain.Percentage;
import com.red_escuela.backend.shared.domain.SignedPercentage;

import java.util.List;
import java.util.Optional;

public record ForecastOfferProjection(ForecastOffer offer, Money projected, Percentage share, List<ForecastMonthAmount> monthly, long activeStudents,
                                      long enrollmentFeePaidStudents, Money previousTwelveMonthsPaid, Optional<SignedPercentage> changeVsPrevious) {

    public ForecastOfferProjection {
        monthly = List.copyOf(monthly);
    }
}
