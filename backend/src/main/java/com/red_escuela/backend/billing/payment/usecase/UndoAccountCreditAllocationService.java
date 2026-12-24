package com.red_escuela.backend.billing.payment.usecase;

import com.red_escuela.backend.billing.payment.domain.UndoneAccountCreditAllocation;
import com.red_escuela.backend.billing.payment.service.PaymentReversalOperationRunner;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class UndoAccountCreditAllocationService implements UndoAccountCreditAllocationUseCase {
    private final PaymentReversalOperationRunner operationRunner;

    public UndoAccountCreditAllocationService(PaymentReversalOperationRunner operationRunner) {
        this.operationRunner = operationRunner;
    }

    @Override
    public UndoneAccountCreditAllocation undoAllocation(Long studentId, Long allocationId, String reason) {
        return operationRunner.runAllocationUndo(studentId, allocationId, reason);
    }
}
