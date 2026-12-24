package com.red_escuela.backend.enrollment.exception;

import com.red_escuela.backend.shared.exception.ConflictException;

public class PlanTransitionBatchNotPreviewableException extends ConflictException {
    public PlanTransitionBatchNotPreviewableException(Long batchId) {
        super("El lote de pase " + batchId + " ya no admite recalcular la vista previa");
    }
}
