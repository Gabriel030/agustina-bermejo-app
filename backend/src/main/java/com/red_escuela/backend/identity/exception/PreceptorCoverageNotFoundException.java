package com.red_escuela.backend.identity.exception;

import com.red_escuela.backend.shared.exception.NotFoundException;

public class PreceptorCoverageNotFoundException extends NotFoundException {
    public PreceptorCoverageNotFoundException(Long id) {
        super("No existe el reemplazo " + id);
    }
}
