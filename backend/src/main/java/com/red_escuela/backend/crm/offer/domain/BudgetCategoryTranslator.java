package com.red_escuela.backend.crm.offer.domain;

import com.red_escuela.backend.crm.budget.domain.DiscountBudgetCategory;

public final class BudgetCategoryTranslator {

    private BudgetCategoryTranslator() {
    }

    public static com.red_escuela.backend.shared.module.DiscountBudgetCategory toPort(DiscountBudgetCategory category) {
        return switch (category) {
            case ENROLLMENT_FEE -> com.red_escuela.backend.shared.module.DiscountBudgetCategory.ENROLLMENT_FEE;
            case SCHOLARSHIP_INSTALLMENTS -> com.red_escuela.backend.shared.module.DiscountBudgetCategory.INSTALLMENTS;
            case FULL_PAYMENT -> com.red_escuela.backend.shared.module.DiscountBudgetCategory.FULL_PAYMENT;
            case COURSE -> com.red_escuela.backend.shared.module.DiscountBudgetCategory.COURSE;
            case RETENTION -> com.red_escuela.backend.shared.module.DiscountBudgetCategory.RETENTION;
        };
    }
}
