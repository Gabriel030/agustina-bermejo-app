package com.red_escuela.backend.billing.recipient.exception;

import com.red_escuela.backend.shared.exception.BadRequestException;

public class InvalidBillingDocumentNumberException extends BadRequestException {

    public InvalidBillingDocumentNumberException() {
        super("El número de documento no es válido");
    }
}
