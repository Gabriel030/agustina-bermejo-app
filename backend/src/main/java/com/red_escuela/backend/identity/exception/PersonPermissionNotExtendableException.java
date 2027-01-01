package com.red_escuela.backend.identity.exception;

import com.red_escuela.backend.shared.exception.UnprocessableEntityException;

public class PersonPermissionNotExtendableException extends UnprocessableEntityException {

    public PersonPermissionNotExtendableException(String permissionCode) {
        super("El permiso " + permissionCode + " es fijo y no admite cambios por persona");
    }
}
