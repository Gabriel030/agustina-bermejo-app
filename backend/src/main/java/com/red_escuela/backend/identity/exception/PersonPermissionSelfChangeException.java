package com.red_escuela.backend.identity.exception;

import com.red_escuela.backend.shared.exception.ForbiddenException;

public class PersonPermissionSelfChangeException extends ForbiddenException {

    public PersonPermissionSelfChangeException() {
        super("No podés cambiar tus propios permisos");
    }
}
