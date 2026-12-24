package com.red_escuela.backend.billing.payment.usecase;

import com.red_escuela.backend.billing.payment.domain.UndoneAccountCreditAllocation;

public interface UndoAccountCreditAllocationUseCase {
    UndoneAccountCreditAllocation undoAllocation(Long studentId, Long allocationId, String reason);
}
