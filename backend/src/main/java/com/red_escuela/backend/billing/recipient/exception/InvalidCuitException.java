package com.red_escuela.backend.billing.recipient.exception;

import com.red_escuela.backend.shared.exception.BadRequestException;

public class InvalidCuitException extends BadRequestException {

    public InvalidCuitException() {
        super("El CUIT no es válido");
    }
}
