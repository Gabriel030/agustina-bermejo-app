package com.red_escuela.backend.identity.exception;

import com.red_escuela.backend.shared.exception.ConflictException;

public class PreceptorCoverageDestinationInvalidException extends ConflictException {
    public PreceptorCoverageDestinationInvalidException(Long personId) {
        super("La persona " + personId + " no es un preceptor activo: no puede recibir la cobertura");
    }
}
