package com.red_escuela.backend.identity.exception;

import com.red_escuela.backend.shared.exception.ConflictException;

public class PreceptorCoverageOverlapException extends ConflictException {
    public PreceptorCoverageOverlapException() {
        super("Ya hay un reemplazo del titular sobre alguna de esas comisiones o cohortes en esas fechas");
    }
}
