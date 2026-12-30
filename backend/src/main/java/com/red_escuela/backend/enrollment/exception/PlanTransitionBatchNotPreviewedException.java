package com.red_escuela.backend.enrollment.exception;

import com.red_escuela.backend.shared.exception.ConflictException;

public class PlanTransitionBatchNotPreviewedException extends ConflictException {
    public PlanTransitionBatchNotPreviewedException(Long batchId) {
        super("El lote de pase " + batchId + " todavía no tiene vista previa");
    }
}
