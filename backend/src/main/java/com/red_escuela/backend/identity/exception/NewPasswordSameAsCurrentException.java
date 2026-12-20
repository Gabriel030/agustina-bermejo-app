package com.red_escuela.backend.identity.exception;

import com.red_escuela.backend.shared.exception.BadRequestException;

public class NewPasswordSameAsCurrentException extends BadRequestException {
    public NewPasswordSameAsCurrentException() {
        super("La contraseña nueva tiene que ser distinta de la actual");
    }
}
