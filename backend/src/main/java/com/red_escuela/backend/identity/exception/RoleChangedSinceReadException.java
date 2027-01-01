package com.red_escuela.backend.identity.exception;

import com.red_escuela.backend.shared.exception.ConflictException;

public class RoleChangedSinceReadException extends ConflictException {
    public RoleChangedSinceReadException(String role) {
        super("El rol " + role + " cambió desde que lo abriste. Actualizá la pantalla y volvé a intentar");
    }
}
