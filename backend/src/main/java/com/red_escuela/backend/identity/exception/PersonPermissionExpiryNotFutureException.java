package com.red_escuela.backend.identity.exception;

import com.red_escuela.backend.shared.exception.BadRequestException;

public class PersonPermissionExpiryNotFutureException extends BadRequestException {

    public PersonPermissionExpiryNotFutureException() {
        super("La fecha de vencimiento tiene que ser futura");
    }
}
