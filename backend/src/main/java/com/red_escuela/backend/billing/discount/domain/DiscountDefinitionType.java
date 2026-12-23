package com.red_escuela.backend.billing.discount.domain;

import com.red_escuela.backend.billing.invoice.domain.DiscountType;

import java.util.Optional;

public enum DiscountDefinitionType {
    SCHOLARSHIP,
    COHORT_PROMOTION,
    ANNUAL_UPFRONT,
    PAYMENT_METHOD,
    COHORT_ENTRY,
    INDIVIDUAL;

    public Optional<DiscountType> grantedAs() {
        return switch (this) {
            case SCHOLARSHIP -> Optional.of(DiscountType.SCHOLARSHIP);
            case INDIVIDUAL -> Optional.of(DiscountType.INDIVIDUAL);
            case COHORT_PROMOTION, ANNUAL_UPFRONT, PAYMENT_METHOD, COHORT_ENTRY -> Optional.empty();
        };
    }
}
