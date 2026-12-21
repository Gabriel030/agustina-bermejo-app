package com.red_escuela.backend.shared.module;

import com.red_escuela.backend.shared.pricing.OfferingReference;

import java.util.Objects;
import java.util.Optional;

public record DiscountCostQuery(Long discountDefinitionId, OfferingReference offering, Optional<DiscountTerms> terms, int coveredInstallments) {

    public DiscountCostQuery {
        Objects.requireNonNull(discountDefinitionId, "discountDefinitionId");
        Objects.requireNonNull(offering, "offering");
        Objects.requireNonNull(terms, "terms");
    }
}
