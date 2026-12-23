package com.red_escuela.backend.billing.account.dto;

import com.red_escuela.backend.billing.payment.operation.UndoneAccountCreditAllocation;
import com.red_escuela.backend.shared.domain.Money;

import java.time.LocalDate;

public record UndoneAccountCreditAllocationResponse(Long allocationId, Long reversalId, Long invoiceId, Money amount, LocalDate effectiveDate) {

    public static UndoneAccountCreditAllocationResponse from(UndoneAccountCreditAllocation undone) {
        return new UndoneAccountCreditAllocationResponse(undone.allocationId(), undone.reversalId(), undone.invoiceId(), undone.amount(), undone.effectiveDate());
    }
}
