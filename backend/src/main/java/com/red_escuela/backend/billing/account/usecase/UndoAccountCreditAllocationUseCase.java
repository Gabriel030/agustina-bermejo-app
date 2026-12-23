package com.red_escuela.backend.billing.account.usecase;

import com.red_escuela.backend.billing.account.domain.UndoneAccountCreditAllocation;

public interface UndoAccountCreditAllocationUseCase {
    UndoneAccountCreditAllocation undoAllocation(Long studentId, Long allocationId, String reason);
}
