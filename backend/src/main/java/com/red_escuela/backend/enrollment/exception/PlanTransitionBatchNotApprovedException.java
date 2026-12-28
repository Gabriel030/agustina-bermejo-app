package com.red_escuela.backend.enrollment.exception;

import com.red_escuela.backend.shared.exception.ConflictException;

public class PlanTransitionBatchNotApprovedException extends ConflictException {

    public PlanTransitionBatchNotApprovedException(Long batchId) {
        super("PLAN_TRANSITION_BATCH_NOT_APPROVED", "El lote de pase " + batchId + " no está aprobado");
    }
}
