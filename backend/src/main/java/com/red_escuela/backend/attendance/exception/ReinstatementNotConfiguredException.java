package com.red_escuela.backend.attendance.exception;

import com.red_escuela.backend.shared.exception.ConflictException;

public class ReinstatementNotConfiguredException extends ConflictException {
    public ReinstatementNotConfiguredException() {
        super("La reincorporación está deshabilitada hasta que se configure el tope por alumno y ciclo");
    }
}
