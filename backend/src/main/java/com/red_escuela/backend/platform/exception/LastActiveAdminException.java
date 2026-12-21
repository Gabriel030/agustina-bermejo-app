package com.red_escuela.backend.platform.exception;

import com.red_escuela.backend.shared.exception.ConflictException;

public class LastActiveAdminException extends ConflictException {
    public LastActiveAdminException() {
        super("No se puede dar de baja al único ADMIN activo del instituto");
    }
}
