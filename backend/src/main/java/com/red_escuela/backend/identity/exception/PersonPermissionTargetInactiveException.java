package com.red_escuela.backend.identity.exception;

import com.red_escuela.backend.shared.exception.UnprocessableEntityException;

public class PersonPermissionTargetInactiveException extends UnprocessableEntityException {

    public PersonPermissionTargetInactiveException() {
        super("La persona está dada de baja");
    }
}
