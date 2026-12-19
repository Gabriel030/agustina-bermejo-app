package com.red_escuela.backend.attendance.exception;

import com.red_escuela.backend.shared.exception.NotFoundException;

public class ReinstatementNotFoundException extends NotFoundException {
    public ReinstatementNotFoundException(Long enrollmentId) {
        super("No hay reincorporación para la inscripción " + enrollmentId);
    }
}
