package com.red_escuela.backend.identity.exception;

import com.red_escuela.backend.shared.exception.ConflictException;

public class PersonPermissionExtensionAlreadyExistsException extends ConflictException {

    public PersonPermissionExtensionAlreadyExistsException(String permissionCode) {
        super("La persona ya tiene un cambio vigente sobre el permiso " + permissionCode);
    }
}
