package com.red_escuela.backend.identity.exception;

import com.red_escuela.backend.shared.exception.ConflictException;

public class EmailAlreadyVerifiedException extends ConflictException {
    public EmailAlreadyVerifiedException(Long studentId) {
        super("El correo del alumno " + studentId + " ya está verificado");
    }
}
