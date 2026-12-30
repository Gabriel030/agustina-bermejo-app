package com.red_escuela.backend.enrollment.exception;

import com.red_escuela.backend.shared.exception.ForbiddenException;

public class PlanTransitionNotSegregatedException extends ForbiddenException {
    public PlanTransitionNotSegregatedException(Long batchId) {
        super("Quien envió el lote de pase " + batchId + " no puede aprobarlo: lo tiene que aprobar otra persona");
    }
}
