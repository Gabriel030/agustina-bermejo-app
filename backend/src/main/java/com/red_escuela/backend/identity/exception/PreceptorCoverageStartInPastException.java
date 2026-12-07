package com.red_escuela.backend.identity.exception;

import com.red_escuela.backend.shared.exception.BadRequestException;

public class PreceptorCoverageStartInPastException extends BadRequestException {
    public PreceptorCoverageStartInPastException() {
        super("La fecha de inicio del reemplazo no puede ser anterior a hoy");
    }
}
