package com.red_escuela.backend.billing.reporting.domain;

import java.util.List;

public record ForecastProjection(List<ForecastCharge> charges, List<ForecastPossibleFact> possibles, List<ForecastSkip> skipped) {

    public ForecastProjection {
        charges = List.copyOf(charges);
        possibles = List.copyOf(possibles);
        skipped = List.copyOf(skipped);
    }
}
