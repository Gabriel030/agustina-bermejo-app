package com.red_escuela.backend.identity.exception;

import com.red_escuela.backend.shared.exception.ConflictException;

public class PreceptorCoverageNotEndableException extends ConflictException {
    public PreceptorCoverageNotEndableException() {
        super("Solo se puede finalizar un reemplazo vigente");
    }
}
