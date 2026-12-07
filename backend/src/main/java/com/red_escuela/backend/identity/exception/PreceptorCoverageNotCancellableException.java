package com.red_escuela.backend.identity.exception;

import com.red_escuela.backend.shared.exception.ConflictException;

public class PreceptorCoverageNotCancellableException extends ConflictException {
    public PreceptorCoverageNotCancellableException() {
        super("Solo se puede cancelar un reemplazo que todavía no empezó");
    }
}
