package com.red_escuela.backend.identity.exception;

import com.red_escuela.backend.shared.exception.ForbiddenException;

public class RoleExceedsActorPermissionsException extends ForbiddenException {

    public RoleExceedsActorPermissionsException(String roleLabel) {
        super("No podés asignar el rol " + roleLabel + ": tiene permisos que tu rol no tiene");
    }
}
