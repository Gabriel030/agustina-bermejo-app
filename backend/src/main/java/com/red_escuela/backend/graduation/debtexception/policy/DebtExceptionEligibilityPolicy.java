package com.red_escuela.backend.graduation.debtexception.policy;

import com.red_escuela.backend.shared.domain.Money;

public class DebtExceptionEligibilityPolicy {

    public boolean isEligible(Money outstandingDebt) {
        Money noDebt = Money.zero(outstandingDebt.currency());
        return outstandingDebt.isGreaterThan(noDebt);
    }
}
