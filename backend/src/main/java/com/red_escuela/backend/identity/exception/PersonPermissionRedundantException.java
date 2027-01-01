package com.red_escuela.backend.identity.exception;

import com.red_escuela.backend.shared.exception.UnprocessableEntityException;

public class PersonPermissionRedundantException extends UnprocessableEntityException {

    public PersonPermissionRedundantException(String permissionCode, String role) {
        super("El cambio sobre " + permissionCode + " no modifica lo que ya define el rol " + role);
    }
}
