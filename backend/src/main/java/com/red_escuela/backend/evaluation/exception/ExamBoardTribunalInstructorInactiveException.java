package com.red_escuela.backend.evaluation.exception;

import com.red_escuela.backend.shared.exception.UnprocessableEntityException;

public class ExamBoardTribunalInstructorInactiveException extends UnprocessableEntityException {
    public ExamBoardTribunalInstructorInactiveException(Long instructorId) {
        super("El docente " + instructorId + " no está activo y no puede integrar un tribunal");
    }
}
