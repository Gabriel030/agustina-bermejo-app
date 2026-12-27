package com.red_escuela.backend.billing.annualupfront.service;

import com.red_escuela.backend.billing.pricing.domain.PriceVersionResolution;
import com.red_escuela.backend.shared.domain.Money;
import org.springframework.lang.Nullable;

import java.time.LocalDate;
import java.util.Optional;

public record AnnualUpfrontListPrice(LocalDate effectiveOn, int installmentCount, @Nullable Money listAmount, @Nullable Money finalAmount) {

    public static AnnualUpfrontListPrice of(LocalDate effectiveOn, int installmentCount, Optional<PriceVersionResolution> resolution) {
        Money listAmount = resolution.map(found -> found.listAmount().value()).orElse(null);
        Money finalAmount = resolution.map(found -> found.finalAmount().value()).orElse(null);
        return new AnnualUpfrontListPrice(effectiveOn, installmentCount, listAmount, finalAmount);
    }
}
