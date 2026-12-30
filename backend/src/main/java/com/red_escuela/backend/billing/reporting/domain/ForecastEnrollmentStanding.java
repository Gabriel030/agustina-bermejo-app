package com.red_escuela.backend.billing.reporting.domain;

import java.util.Objects;

public record ForecastEnrollmentStanding(ForecastOffer offer, Long enrollmentId, boolean enrollmentFeeSettled) {

    public ForecastEnrollmentStanding {
        Objects.requireNonNull(offer, "offer");
        Objects.requireNonNull(enrollmentId, "enrollmentId");
    }
}
