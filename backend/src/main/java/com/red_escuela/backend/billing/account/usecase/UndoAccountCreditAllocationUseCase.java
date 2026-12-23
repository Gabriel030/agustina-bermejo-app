package com.red_escuela.backend.billing.account.usecase;

import com.red_escuela.backend.billing.payment.operation.UndoneAccountCreditAllocation;

public interface UndoAccountCreditAllocationUseCase {
    UndoneAccountCreditAllocation undoAllocation(Long studentId, Long allocationId, String reason);
}
