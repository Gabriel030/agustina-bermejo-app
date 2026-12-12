package com.red_escuela.backend.platform.exception;

import com.red_escuela.backend.shared.exception.NotFoundException;

public class InstituteNotFoundException extends NotFoundException {
    public InstituteNotFoundException(Long instituteId) {
        super("No existe el instituto " + instituteId);
    }
}
