package com.red_escuela.backend.identity.exception;

import com.red_escuela.backend.shared.exception.BadRequestException;

public class TemporaryCredentialsEmailMissingException extends BadRequestException {
    public TemporaryCredentialsEmailMissingException(Long personId) {
        super("La persona " + personId + " no tiene email para recibir su contraseña temporal");
    }
}
