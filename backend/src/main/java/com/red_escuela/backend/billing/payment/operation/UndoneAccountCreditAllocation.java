package com.red_escuela.backend.billing.payment.operation;

import com.red_escuela.backend.billing.account.domain.PaymentAllocation;
import com.red_escuela.backend.shared.domain.Money;

import java.time.LocalDate;

public record UndoneAccountCreditAllocation(Long allocationId, Long reversalId, Long invoiceId, Long studentCurrentAccountId, Money amount, LocalDate effectiveDate) {

    public static UndoneAccountCreditAllocation of(PaymentAllocation allocation, PaymentAllocation reversal) {
        return new UndoneAccountCreditAllocation(allocation.getId(), reversal.getId(), allocation.getInvoiceId(), allocation.getStudentCurrentAccountId(),
                allocation.getAmount().value(), reversal.getEffectiveDate());
    }
}
