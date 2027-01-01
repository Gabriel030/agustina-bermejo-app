package com.red_escuela.backend.identity.exception;

import com.red_escuela.backend.shared.exception.ConflictException;

public class SystemRoleNotEditableException extends ConflictException {
    public SystemRoleNotEditableException(String role) {
        super("El rol " + role + " es del sistema y no se puede modificar ni borrar");
    }
}
