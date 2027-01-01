package com.red_escuela.backend.identity.exception;

import com.red_escuela.backend.shared.exception.BadRequestException;

public class PersonPermissionExpiryRequiredException extends BadRequestException {

    public PersonPermissionExpiryRequiredException(String permissionCode) {
        super("Ampliar un permiso de dinero exige una fecha de vencimiento: " + permissionCode);
    }
}
