package com.red_escuela.backend.attendance.exception;

import com.red_escuela.backend.shared.exception.ConflictException;

public class ReinstatementLimitReachedException extends ConflictException {
    public ReinstatementLimitReachedException(int limit) {
        super("El alumno ya alcanzó el tope de " + limit + " reincorporaciones en este ciclo");
    }
}
