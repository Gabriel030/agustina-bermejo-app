package com.red_escuela.backend.billing.discount.policy;

import com.red_escuela.backend.billing.discount.domain.DiscountDefinitionDraft;
import com.red_escuela.backend.billing.discount.domain.DiscountDefinitionType;
import com.red_escuela.backend.billing.invoice.domain.InvoiceType;
import com.red_escuela.backend.shared.domain.policy.Policy;
import com.red_escuela.backend.shared.domain.policy.PolicyRule;
import com.red_escuela.backend.shared.domain.policy.PolicyVerdict;

@PolicyRule(violationCodes = {"INVALID_DISCOUNT_DEFINITION"}, decisions = {"D-576"})
public final class EarlyPaymentTermsPolicy implements Policy<DiscountDefinitionCheck> {
    private static final String CODE = "INVALID_DISCOUNT_DEFINITION";
    private static final int FIRST_LIMIT_DAY = 1;
    private static final int LAST_LIMIT_DAY = 28;

    @Override
    public String ruleName() {
        return "EarlyPaymentTermsPolicy";
    }

    @Override
    public PolicyVerdict evaluateRule(DiscountDefinitionCheck check) {
        DiscountDefinitionDraft draft = check.draft();
        boolean earlyPayment = draft.discountType() == DiscountDefinitionType.EARLY_PAYMENT;
        if (!earlyPayment) {
            return draft.earlyPaymentLimitDay() == null
                    ? PolicyVerdict.allow(ruleName())
                    : PolicyVerdict.deny(ruleName(), CODE, "El día límite solo aplica al pronto pago.");
        }
        if (!isWithinMonthRange(draft.earlyPaymentLimitDay())) {
            return PolicyVerdict.deny(ruleName(), CODE, "El día límite del pronto pago va del 1 al 28.");
        }
        if (draft.applicableInvoiceType() != InvoiceType.MONTHLY_INSTALLMENT) {
            return PolicyVerdict.deny(ruleName(), CODE, "El pronto pago solo aplica a cuotas mensuales.");
        }
        return PolicyVerdict.allow(ruleName());
    }

    private boolean isWithinMonthRange(Integer limitDay) {
        return limitDay != null && limitDay >= FIRST_LIMIT_DAY && limitDay <= LAST_LIMIT_DAY;
    }
}
