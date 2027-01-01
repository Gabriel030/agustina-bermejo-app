package com.red_escuela.backend.identity.exception;

import com.red_escuela.backend.shared.exception.UnprocessableEntityException;

public class PersonPermissionRoleNotAssignedException extends UnprocessableEntityException {

    public PersonPermissionRoleNotAssignedException(String role) {
        super("La persona no tiene el rol " + role);
    }
}
