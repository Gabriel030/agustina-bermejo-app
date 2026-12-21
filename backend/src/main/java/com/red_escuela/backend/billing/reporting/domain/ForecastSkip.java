package com.red_escuela.backend.billing.reporting.domain;

import java.util.Objects;

public record ForecastSkip(Long enrollmentId, String code) {

    public ForecastSkip {
        Objects.requireNonNull(enrollmentId, "enrollmentId");
        Objects.requireNonNull(code, "code");
    }
}
