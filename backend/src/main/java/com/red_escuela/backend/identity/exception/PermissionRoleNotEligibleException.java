package com.red_escuela.backend.identity.exception;

import com.red_escuela.backend.shared.exception.UnprocessableEntityException;

public class PermissionRoleNotEligibleException extends UnprocessableEntityException {
    public PermissionRoleNotEligibleException(String permissionCode, String role) {
        super("El permiso " + permissionCode + " no se puede asignar al rol " + role);
    }
}
