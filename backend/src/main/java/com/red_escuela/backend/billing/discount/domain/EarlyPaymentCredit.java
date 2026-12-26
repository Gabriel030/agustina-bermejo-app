package com.red_escuela.backend.billing.discount.domain;

import com.red_escuela.backend.shared.domain.MonetaryAdjustment;
import com.red_escuela.backend.shared.domain.NonNegativeMoney;

import java.util.Objects;
import java.util.Optional;

public final class EarlyPaymentCredit {

    private EarlyPaymentCredit() {
    }

    public static NonNegativeMoney over(MonetaryAdjustment calculation, Optional<NonNegativeMoney> capPerInvoice, NonNegativeMoney lineAmount,
                                        NonNegativeMoney discountAlreadyApplied) {
        Objects.requireNonNull(discountAlreadyApplied, "discountAlreadyApplied");
        NonNegativeMoney earlyPaymentSaving = DiscountSavingCalculator.calculateSavingOnFinalPrice(calculation, lineAmount, capPerInvoice);
        return earlyPaymentSaving.minusNotBelowZero(discountAlreadyApplied);
    }
}
