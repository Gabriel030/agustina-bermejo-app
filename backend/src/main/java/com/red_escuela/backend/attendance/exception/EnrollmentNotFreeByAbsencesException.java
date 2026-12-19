package com.red_escuela.backend.attendance.exception;

import com.red_escuela.backend.shared.exception.ConflictException;

public class EnrollmentNotFreeByAbsencesException extends ConflictException {
    public EnrollmentNotFreeByAbsencesException(Long enrollmentId) {
        super("La inscripción " + enrollmentId + " no está libre por inasistencias");
    }
}
