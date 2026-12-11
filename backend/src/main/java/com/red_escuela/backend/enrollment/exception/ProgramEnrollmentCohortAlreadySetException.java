package com.red_escuela.backend.enrollment.exception;

import com.red_escuela.backend.shared.exception.ConflictException;

public class ProgramEnrollmentCohortAlreadySetException extends ConflictException {
    public ProgramEnrollmentCohortAlreadySetException(Long programEnrollmentId) {
        super("La matriculación " + programEnrollmentId + " ya tiene cohorte asignada");
    }
}
