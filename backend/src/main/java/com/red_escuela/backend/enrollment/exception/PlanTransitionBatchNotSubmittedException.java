package com.red_escuela.backend.enrollment.exception;

import com.red_escuela.backend.shared.exception.ConflictException;

public class PlanTransitionBatchNotSubmittedException extends ConflictException {
    public PlanTransitionBatchNotSubmittedException(Long batchId) {
        super("El lote de pase " + batchId + " no está enviado a aprobación");
    }
}
