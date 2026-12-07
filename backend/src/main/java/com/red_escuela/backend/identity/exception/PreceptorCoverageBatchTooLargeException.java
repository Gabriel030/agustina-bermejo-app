package com.red_escuela.backend.identity.exception;

import com.red_escuela.backend.shared.exception.ConflictException;

public class PreceptorCoverageBatchTooLargeException extends ConflictException {
    public PreceptorCoverageBatchTooLargeException(int maxTargets) {
        super("El lote supera el máximo de " + maxTargets + " destinos");
    }
}
