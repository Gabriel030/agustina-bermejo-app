package com.red_escuela.backend.crm.offer.domain;

import com.red_escuela.backend.crm.budget.domain.DiscountBudgetLine;
import com.red_escuela.backend.shared.module.DiscountOfferKind;

public final class BudgetLineTranslator {

    private BudgetLineTranslator() {
    }

    public static DiscountBudgetLine toBudgetLine(DiscountOfferKind kind) {
        return switch (kind) {
            case SCHOLARSHIP -> DiscountBudgetLine.SCHOLARSHIPS;
            case INDIVIDUAL -> DiscountBudgetLine.INDIVIDUAL_OFFERS;
        };
    }
}
