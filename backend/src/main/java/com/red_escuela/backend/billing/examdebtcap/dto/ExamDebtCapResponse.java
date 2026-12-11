package com.red_escuela.backend.billing.examdebtcap.dto;

import com.red_escuela.backend.shared.module.BillingMode;

public record ExamDebtCapResponse(boolean enabled, int maxOverdueInstallments, long version, BillingMode billingMode, boolean effective) {

    public static ExamDebtCapResponse from(ExamDebtCapView view) {
        return new ExamDebtCapResponse(view.enabled(), view.maxOverdueInstallments(), view.version(), view.billingMode(), view.effective());
    }
}
