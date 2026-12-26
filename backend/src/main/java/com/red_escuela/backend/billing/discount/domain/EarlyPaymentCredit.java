package com.red_escuela.backend.billing.discount.domain;

import com.red_escuela.backend.shared.domain.MonetaryAdjustment;
import com.red_escuela.backend.shared.domain.NonNegativeMoney;

import java.util.Objects;
import java.util.Optional;

public final class EarlyPaymentCredit {

    private EarlyPaymentCredit() {
    }

    public static NonNegativeMoney savingOver(MonetaryAdjustment calculation, Optional<NonNegativeMoney> capPerInvoice, NonNegativeMoney lineAmount) {
        return DiscountSavingCalculator.calculateSavingOnFinalPrice(calculation, lineAmount, capPerInvoice);
    }

    public static NonNegativeMoney over(MonetaryAdjustment calculation, Optional<NonNegativeMoney> capPerInvoice, NonNegativeMoney lineAmount,
                                        NonNegativeMoney discountAlreadyApplied) {
        Objects.requireNonNull(discountAlreadyApplied, "discountAlreadyApplied");
        NonNegativeMoney earlyPaymentSaving = savingOver(calculation, capPerInvoice, lineAmount);
        return earlyPaymentSaving.minusNotBelowZero(discountAlreadyApplied);
    }
}
