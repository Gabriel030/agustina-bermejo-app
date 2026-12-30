package com.red_escuela.backend.evaluation.exception;

import com.red_escuela.backend.shared.exception.BadRequestException;

public class ExamBoardTribunalDuplicateInstructorException extends BadRequestException {
    public ExamBoardTribunalDuplicateInstructorException(Long instructorId) {
        super("El docente " + instructorId + " figura más de una vez en el tribunal");
    }
}
