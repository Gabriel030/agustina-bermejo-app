package com.red_escuela.backend.evaluation.exception;

import com.red_escuela.backend.shared.exception.UnprocessableEntityException;

public class ExamBoardTribunalInstructorNotQualifiedException extends UnprocessableEntityException {
    public ExamBoardTribunalInstructorNotQualifiedException(Long instructorId, Long examBoardId) {
        super("El docente " + instructorId + " no dicta la materia de la mesa " + examBoardId);
    }
}
