package com.red_escuela.backend.identity.exception;

import com.red_escuela.backend.shared.exception.ConflictException;

public class PreceptorCoverageReplacementNotActiveException extends ConflictException {
    public PreceptorCoverageReplacementNotActiveException() {
        super("El reemplazante no está activo");
    }
}
