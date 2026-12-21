package com.red_escuela.backend.billing.discount.service;

import com.red_escuela.backend.shared.domain.MonetaryAdjustment;
import com.red_escuela.backend.shared.module.DiscountTerms;

import java.util.Optional;

final class DiscountTermsTranslator {

    private DiscountTermsTranslator() {
    }

    static MonetaryAdjustment toAdjustment(DiscountTerms terms) {
        return terms.percentage().<MonetaryAdjustment>map(MonetaryAdjustment.Proportional::new)
                .orElseGet(() -> new MonetaryAdjustment.Nominal(terms.amount().orElseThrow()));
    }

    static Optional<DiscountTerms> toTerms(MonetaryAdjustment adjustment) {
        if (adjustment == null) {
            return Optional.empty();
        }
        return Optional.of(switch (adjustment) {
            case MonetaryAdjustment.Proportional proportional -> DiscountTerms.ofPercentage(proportional.rate());
            case MonetaryAdjustment.Nominal nominal -> DiscountTerms.ofAmount(nominal.amount());
        });
    }
}
