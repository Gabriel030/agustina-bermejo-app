package com.red_escuela.backend.billing.payment.exception;

import com.red_escuela.backend.shared.exception.BadRequestException;

public class InvalidBankCbuException extends BadRequestException {

    public InvalidBankCbuException() {
        super("El CBU debe tener 22 dígitos con dígitos verificadores válidos");
    }
}
