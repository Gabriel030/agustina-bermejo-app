package com.red_escuela.backend.identity.exception;

import com.red_escuela.backend.shared.exception.UnprocessableEntityException;

public class PermissionModeNotAllowedException extends UnprocessableEntityException {
    public PermissionModeNotAllowedException(String module) {
        super("El módulo " + module + " ya no tiene reglas por rol: solo admite el modo Activo, otro modo dejaría a todos sin acceso");
    }
}
