package com.red_escuela.backend.billing.reporting.domain;

import java.util.Objects;

public record ForecastOffer(ForecastOfferType type, Long id, String name) {

    public ForecastOffer {
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(name, "name");
    }
}
