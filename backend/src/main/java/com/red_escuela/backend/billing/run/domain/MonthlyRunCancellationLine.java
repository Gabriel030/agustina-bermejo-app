package com.red_escuela.backend.billing.run.domain;

import com.red_escuela.backend.shared.domain.NonNegativeMoney;

public record MonthlyRunCancellationLine(Long invoiceId, String invoiceNumber, NonNegativeMoney outstandingAmount, MonthlyRunCancellationSkipReason skipReason, String stateKey) {

    public boolean cancellable() {
        return skipReason == null;
    }
}
