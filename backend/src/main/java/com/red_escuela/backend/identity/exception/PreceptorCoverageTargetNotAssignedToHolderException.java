package com.red_escuela.backend.identity.exception;

import com.red_escuela.backend.shared.exception.ConflictException;

public class PreceptorCoverageTargetNotAssignedToHolderException extends ConflictException {
    public PreceptorCoverageTargetNotAssignedToHolderException() {
        super("El titular no tiene asignada alguna de las comisiones o cohortes del reemplazo");
    }
}
