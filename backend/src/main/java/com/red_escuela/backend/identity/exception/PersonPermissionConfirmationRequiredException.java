package com.red_escuela.backend.identity.exception;

import com.red_escuela.backend.shared.exception.BadRequestException;

public class PersonPermissionConfirmationRequiredException extends BadRequestException {

    public PersonPermissionConfirmationRequiredException(String permissionCode) {
        super("Este permiso exige una confirmación reforzada: " + permissionCode);
    }
}
