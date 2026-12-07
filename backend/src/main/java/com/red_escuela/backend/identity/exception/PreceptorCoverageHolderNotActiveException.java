package com.red_escuela.backend.identity.exception;

import com.red_escuela.backend.shared.exception.ConflictException;

public class PreceptorCoverageHolderNotActiveException extends ConflictException {
    public PreceptorCoverageHolderNotActiveException() {
        super("El reemplazo temporal solo vale para titulares activos; las bajas se cubren reasignando");
    }
}
