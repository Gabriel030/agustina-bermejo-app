package com.red_escuela.backend.identity.exception;

import com.red_escuela.backend.shared.exception.ConflictException;

public class PreceptorCoverageReplacementAlreadyAssignedException extends ConflictException {
    public PreceptorCoverageReplacementAlreadyAssignedException() {
        super("El reemplazante ya tiene asignada alguna de las comisiones o cohortes del reemplazo");
    }
}
