package com.red_escuela.backend.evaluation.exception;

import com.red_escuela.backend.shared.exception.ConflictException;

public class ExamBoardTribunalMemberAlreadyAssignedException extends ConflictException {
    public ExamBoardTribunalMemberAlreadyAssignedException(Long instructorId, Long examBoardId) {
        super("El docente " + instructorId + " ya integra el tribunal de la mesa " + examBoardId);
    }
}
