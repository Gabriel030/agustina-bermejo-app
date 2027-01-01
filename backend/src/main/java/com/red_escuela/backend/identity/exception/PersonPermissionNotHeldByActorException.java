package com.red_escuela.backend.identity.exception;

import com.red_escuela.backend.shared.exception.ForbiddenException;

public class PersonPermissionNotHeldByActorException extends ForbiddenException {

    public PersonPermissionNotHeldByActorException(String permissionCode) {
        super("No podés otorgar un permiso que tu rol no tiene: " + permissionCode);
    }
}
