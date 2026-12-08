package com.red_escuela.backend.identity.exception;

import com.red_escuela.backend.shared.exception.BadRequestException;

public class PreceptorCoverageTargetsRequiredException extends BadRequestException {
    public PreceptorCoverageTargetsRequiredException() {
        super("El reemplazo debe cubrir al menos una comisión o cohorte");
    }
}
