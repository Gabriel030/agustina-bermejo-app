package com.red_escuela.backend.billing.discount.domain;

import com.red_escuela.backend.billing.invoice.domain.InvoiceType;
import com.red_escuela.backend.shared.module.DiscountBudgetCategory;

import java.util.Set;

public final class DiscountBudgetCategories {

    private DiscountBudgetCategories() {
    }

    public static Set<DiscountBudgetCategory> of(DiscountDefinition definition) {
        return switch (definition.getDiscountType()) {
            case SCHOLARSHIP -> Set.of(DiscountBudgetCategory.INSTALLMENTS, DiscountBudgetCategory.RETENTION);
            case INDIVIDUAL -> Set.of(DiscountBudgetCategory.INSTALLMENTS);
            case ANNUAL_UPFRONT -> Set.of(DiscountBudgetCategory.FULL_PAYMENT);
            case COHORT_ENTRY -> Set.of(DiscountBudgetCategory.ENROLLMENT_FEE);
            case COHORT_PROMOTION -> Set.of(promotionCategoryOf(definition));
            case PAYMENT_METHOD, EARLY_PAYMENT -> Set.of();
        };
    }

    public static boolean isGrantableThroughPort(DiscountDefinition definition) {
        return definition.getDiscountType().grantedAs().isPresent();
    }

    private static DiscountBudgetCategory promotionCategoryOf(DiscountDefinition definition) {
        if (definition.getCourseId() != null) {
            return DiscountBudgetCategory.COURSE;
        }
        return definition.getApplicableInvoiceType() == InvoiceType.ENROLLMENT_FEE ? DiscountBudgetCategory.ENROLLMENT_FEE : DiscountBudgetCategory.INSTALLMENTS;
    }
}
