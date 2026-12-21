package com.red_escuela.backend.identity.exception;

import com.red_escuela.backend.shared.exception.ConflictException;

public class LastActiveDirectorException extends ConflictException {
    public LastActiveDirectorException() {
        super("No se puede dar de baja al único ADMIN activo del instituto");
    }
}
