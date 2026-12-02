package com.red_escuela.backend.identity.exception;

import com.red_escuela.backend.shared.exception.ConflictException;

public class DirectorRoleNotChangeableException extends ConflictException {
    public DirectorRoleNotChangeableException() {
        super("El rol del Director no se puede cambiar");
    }
}
