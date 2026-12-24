package com.red_escuela.backend.crm.budget.domain;

import com.red_escuela.backend.shared.domain.Money;
import com.red_escuela.backend.shared.domain.Percentage;
import com.red_escuela.backend.shared.module.AppliedDiscountSummary;

import java.util.Optional;

public record DiscountRates(AppliedDiscountSummary summary) {

    public Optional<Percentage> total() {
        return rateOf(summary.totalDiscounted());
    }

    public Optional<Percentage> forLine(DiscountBudgetLine line) {
        return rateOf(switch (line) {
            case SCHOLARSHIPS -> summary.scholarships();
            case CAMPAIGNS -> summary.campaigns();
            case INDIVIDUAL_OFFERS -> summary.individualOffers();
        });
    }

    private Optional<Percentage> rateOf(Money discounted) {
        return Percentage.ratio(minorUnits(discounted), minorUnits(summary.grossInstallments()));
    }

    private static long minorUnits(Money money) {
        return money.amount().movePointRight(2).longValueExact();
    }
}
