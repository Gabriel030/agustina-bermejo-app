package com.red_escuela.backend.evaluation.exception;

import com.red_escuela.backend.shared.exception.ConflictException;

public class ExamBoardRegistrationWithoutFinalGradeException extends ConflictException {
    public ExamBoardRegistrationWithoutFinalGradeException(Long registrationId) {
        super("La inscripción " + registrationId + " no tiene nota final para corregir");
    }
}
