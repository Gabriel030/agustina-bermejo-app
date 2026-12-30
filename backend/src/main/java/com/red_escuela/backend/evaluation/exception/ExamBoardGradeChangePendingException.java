package com.red_escuela.backend.evaluation.exception;

import com.red_escuela.backend.shared.exception.ConflictException;

public class ExamBoardGradeChangePendingException extends ConflictException {
    public ExamBoardGradeChangePendingException(Long registrationId) {
        super("La inscripción " + registrationId + " ya tiene una nota final pendiente de autorizar");
    }
}
