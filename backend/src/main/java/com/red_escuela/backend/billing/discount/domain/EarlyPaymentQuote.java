package com.red_escuela.backend.billing.discount.domain;

import com.red_escuela.backend.shared.domain.MonetaryAdjustment;
import com.red_escuela.backend.shared.domain.NonNegativeMoney;

import java.util.Optional;

public record EarlyPaymentQuote(Long discountDefinitionId, NonNegativeMoney saving, NonNegativeMoney appliedDiscount, NonNegativeMoney credit) {

    public static Optional<EarlyPaymentQuote> of(Long discountDefinitionId, MonetaryAdjustment calculation, Optional<NonNegativeMoney> capPerInvoice,
                                                 NonNegativeMoney lineAmount, NonNegativeMoney appliedDiscount) {
        NonNegativeMoney saving = DiscountSavingCalculator.calculateSavingOnFinalPrice(calculation, lineAmount, capPerInvoice);
        NonNegativeMoney credit = saving.minusNotBelowZero(appliedDiscount);
        if (credit.value().isZero()) {
            return Optional.empty();
        }
        return Optional.of(new EarlyPaymentQuote(discountDefinitionId, saving, appliedDiscount, credit));
    }

    public EarlyPaymentQuote cappedTo(NonNegativeMoney creditable) {
        if (credit.value().isGreaterThan(creditable.value())) {
            return new EarlyPaymentQuote(discountDefinitionId, saving, appliedDiscount, creditable);
        }
        return this;
    }
}
