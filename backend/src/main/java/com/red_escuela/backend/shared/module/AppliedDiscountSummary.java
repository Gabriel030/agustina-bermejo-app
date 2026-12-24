package com.red_escuela.backend.shared.module;

import com.red_escuela.backend.shared.domain.Money;

import java.util.Objects;

public record AppliedDiscountSummary(Money grossInstallments, Money scholarships, Money campaigns, Money individualOffers,
                                     Money automatic) {

    public AppliedDiscountSummary {
        Objects.requireNonNull(grossInstallments, "grossInstallments");
        Objects.requireNonNull(scholarships, "scholarships");
        Objects.requireNonNull(campaigns, "campaigns");
        Objects.requireNonNull(individualOffers, "individualOffers");
        Objects.requireNonNull(automatic, "automatic");
    }

    public Money totalDiscounted() {
        return scholarships.plus(campaigns).plus(individualOffers).plus(automatic);
    }
}
