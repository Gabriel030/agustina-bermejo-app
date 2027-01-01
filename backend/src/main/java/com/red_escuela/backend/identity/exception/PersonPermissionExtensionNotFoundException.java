package com.red_escuela.backend.identity.exception;

import com.red_escuela.backend.shared.exception.NotFoundException;

public class PersonPermissionExtensionNotFoundException extends NotFoundException {

    public PersonPermissionExtensionNotFoundException(Long extensionId) {
        super("No existe un cambio de permiso vigente con id " + extensionId);
    }
}
