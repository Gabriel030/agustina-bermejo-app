package com.red_escuela.backend.identity.exception;

import com.red_escuela.backend.shared.exception.ConflictException;

public class DirectorFixedPermissionNotRevocableException extends ConflictException {
    public DirectorFixedPermissionNotRevocableException(String permissionCode) {
        super("El permiso " + permissionCode + " es exclusivo del Director y no se le puede quitar");
    }
}
