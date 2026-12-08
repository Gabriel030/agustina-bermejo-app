package com.red_escuela.backend.identity.exception;

import com.red_escuela.backend.shared.exception.BadRequestException;

public class PreceptorCoverageDatesInvalidException extends BadRequestException {
    public PreceptorCoverageDatesInvalidException() {
        super("La fecha de fin del reemplazo no puede ser anterior a la de inicio");
    }
}
