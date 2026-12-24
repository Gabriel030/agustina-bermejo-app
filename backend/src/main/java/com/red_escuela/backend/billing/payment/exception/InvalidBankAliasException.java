package com.red_escuela.backend.billing.payment.exception;

import com.red_escuela.backend.shared.exception.BadRequestException;

public class InvalidBankAliasException extends BadRequestException {

    public InvalidBankAliasException() {
        super("El alias debe tener entre 6 y 20 caracteres: letras, números, punto y guion");
    }
}
