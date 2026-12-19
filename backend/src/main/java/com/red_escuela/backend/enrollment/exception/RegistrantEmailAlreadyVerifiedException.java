package com.red_escuela.backend.enrollment.exception;

import com.red_escuela.backend.shared.exception.ConflictException;

public class RegistrantEmailAlreadyVerifiedException extends ConflictException {
    public RegistrantEmailAlreadyVerifiedException(Long registrantId) {
        super("El correo del inscripto " + registrantId + " ya está verificado");
    }
}
