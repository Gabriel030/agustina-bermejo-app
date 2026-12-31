package com.red_escuela.backend.enrollment.policy;

import com.red_escuela.backend.shared.domain.policy.Policy;
import com.red_escuela.backend.shared.domain.policy.PolicyRule;
import com.red_escuela.backend.shared.domain.policy.PolicyVerdict;

import java.time.LocalDate;

@PolicyRule(violationCodes = {"WITHDRAWAL_DATE_OUT_OF_ALLOWED_RANGE"}, decisions = {"D-310"})
public final class WithdrawalDateWithinAllowedRangePolicy implements Policy<WithdrawalDateContext> {

    @Override
    public String ruleName() {
        return "WithdrawalDateWithinAllowedRangePolicy";
    }

    @Override
    public PolicyVerdict evaluateRule(WithdrawalDateContext context) {
        LocalDate effectiveDate = context.effectiveDate();
        boolean isToday = effectiveDate.isEqual(context.today());
        boolean notBeforeEnrollment = context.enrollmentDate().map(enrolledOn -> !effectiveDate.isBefore(enrolledOn)).orElse(true);
        if (isToday && notBeforeEnrollment) {
            return PolicyVerdict.allow(ruleName());
        }
        return PolicyVerdict.deny(ruleName(), "WITHDRAWAL_DATE_OUT_OF_ALLOWED_RANGE",
                "La baja se registra con la fecha de hoy, que no puede ser anterior a la inscripción");
    }
}
