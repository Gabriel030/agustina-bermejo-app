package com.red_escuela.backend.billing.discount.domain;

import com.red_escuela.backend.shared.domain.NonNegativeMoney;

import java.util.Optional;

public record EarlyPaymentQuote(Long discountDefinitionId, NonNegativeMoney saving, NonNegativeMoney appliedDiscount, NonNegativeMoney credit) {

    public static Optional<EarlyPaymentQuote> of(DiscountDefinition definition, NonNegativeMoney lineAmount, NonNegativeMoney appliedDiscount) {
        NonNegativeMoney saving = EarlyPaymentCredit.savingOver(definition.getCalculation(), Optional.ofNullable(definition.getCapPerInvoice()), lineAmount);
        NonNegativeMoney credit = saving.minusNotBelowZero(appliedDiscount);
        if (credit.value().isZero()) {
            return Optional.empty();
        }
        return Optional.of(new EarlyPaymentQuote(definition.getId(), saving, appliedDiscount, credit));
    }

    public EarlyPaymentQuote cappedTo(NonNegativeMoney creditable) {
        if (credit.value().isGreaterThan(creditable.value())) {
            return new EarlyPaymentQuote(discountDefinitionId, saving, appliedDiscount, creditable);
        }
        return this;
    }
}
