package com.red_escuela.backend.enrollment.exception;

import com.red_escuela.backend.shared.exception.NotFoundException;

public class PlanTransitionBatchNotFoundException extends NotFoundException {
    public PlanTransitionBatchNotFoundException(Long batchId) {
        super("Lote de pase de plan no encontrado: " + batchId);
    }
}
