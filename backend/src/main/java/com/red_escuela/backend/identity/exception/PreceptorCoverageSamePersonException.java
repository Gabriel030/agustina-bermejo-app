package com.red_escuela.backend.identity.exception;

import com.red_escuela.backend.shared.exception.BadRequestException;

public class PreceptorCoverageSamePersonException extends BadRequestException {
    public PreceptorCoverageSamePersonException() {
        super("El titular y el reemplazante no pueden ser la misma persona");
    }
}
