package com.red_escuela.backend.billing.reporting.domain;

import java.util.Objects;

public record ForecastEnrollmentRef(ForecastOffer offer, Long enrollmentId) {

    public ForecastEnrollmentRef {
        Objects.requireNonNull(offer, "offer");
        Objects.requireNonNull(enrollmentId, "enrollmentId");
    }
}
