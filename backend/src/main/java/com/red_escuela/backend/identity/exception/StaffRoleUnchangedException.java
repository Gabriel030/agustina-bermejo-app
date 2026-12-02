package com.red_escuela.backend.identity.exception;

import com.red_escuela.backend.shared.exception.ConflictException;

public class StaffRoleUnchangedException extends ConflictException {
    public StaffRoleUnchangedException(String role) {
        super("La persona ya tiene el rol " + role);
    }
}
