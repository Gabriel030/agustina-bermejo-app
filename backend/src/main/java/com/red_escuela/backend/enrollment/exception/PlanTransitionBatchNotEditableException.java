package com.red_escuela.backend.enrollment.exception;

import com.red_escuela.backend.shared.exception.ConflictException;

public class PlanTransitionBatchNotEditableException extends ConflictException {
    public PlanTransitionBatchNotEditableException(Long batchId) {
        super("El lote de pase " + batchId + " ya no admite cambios");
    }
}
