package com.red_escuela.backend.identity.exception;

import com.red_escuela.backend.shared.exception.ForbiddenException;

public class EmailNotVerifiedException extends ForbiddenException {
    public EmailNotVerifiedException() {
        super("Verificá tu email antes de continuar");
    }
}
