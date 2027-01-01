package com.red_escuela.backend.identity.exception;

import com.red_escuela.backend.shared.exception.ConflictException;

public class RoleAlreadyExistsException extends ConflictException {
    public RoleAlreadyExistsException(String label) {
        super("Ya existe un rol con el nombre o el código de " + label);
    }
}
