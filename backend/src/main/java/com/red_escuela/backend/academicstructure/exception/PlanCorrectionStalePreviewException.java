package com.red_escuela.backend.academicstructure.exception;

import com.red_escuela.backend.shared.exception.ConflictException;

public class PlanCorrectionStalePreviewException extends ConflictException {
    public PlanCorrectionStalePreviewException(Long planId) {
        super("La estructura del plan " + planId + " cambió desde la vista previa: volvé a calcular el impacto");
    }
}
