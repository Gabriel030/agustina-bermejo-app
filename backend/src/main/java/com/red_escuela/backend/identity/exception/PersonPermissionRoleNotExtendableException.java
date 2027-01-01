package com.red_escuela.backend.identity.exception;

import com.red_escuela.backend.shared.exception.UnprocessableEntityException;

public class PersonPermissionRoleNotExtendableException extends UnprocessableEntityException {

    public PersonPermissionRoleNotExtendableException(String role) {
        super("El rol " + role + " no admite permisos por persona");
    }
}
