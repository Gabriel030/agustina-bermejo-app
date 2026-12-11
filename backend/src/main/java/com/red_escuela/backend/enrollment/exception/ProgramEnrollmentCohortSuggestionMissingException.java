package com.red_escuela.backend.enrollment.exception;

import com.red_escuela.backend.shared.exception.ConflictException;

public class ProgramEnrollmentCohortSuggestionMissingException extends ConflictException {
    public ProgramEnrollmentCohortSuggestionMissingException(Long programEnrollmentId) {
        super("No hay una cohorte para sugerir a la matriculación " + programEnrollmentId);
    }
}
