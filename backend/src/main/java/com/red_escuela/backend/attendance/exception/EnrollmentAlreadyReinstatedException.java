package com.red_escuela.backend.attendance.exception;

import com.red_escuela.backend.shared.exception.ConflictException;

public class EnrollmentAlreadyReinstatedException extends ConflictException {
    public EnrollmentAlreadyReinstatedException(Long enrollmentId) {
        super("La inscripción " + enrollmentId + " ya fue reincorporada");
    }
}
