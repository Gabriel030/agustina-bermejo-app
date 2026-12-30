package com.red_escuela.backend.identity.exception;

import com.red_escuela.backend.shared.exception.ConflictException;

public class EmailVerificationAddressMissingException extends ConflictException {
    public EmailVerificationAddressMissingException(Long studentId) {
        super("El alumno " + studentId + " no tiene un correo cargado");
    }
}
