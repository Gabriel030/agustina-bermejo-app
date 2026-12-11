package com.red_escuela.backend.billing.examdebtcap.dto;

import com.red_escuela.backend.shared.module.BillingMode;

public record ExamDebtCapView(boolean enabled, int maxOverdueInstallments, long version, BillingMode billingMode, boolean effective) {
}
