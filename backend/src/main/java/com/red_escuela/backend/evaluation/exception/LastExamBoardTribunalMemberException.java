package com.red_escuela.backend.evaluation.exception;

import com.red_escuela.backend.shared.exception.ConflictException;

public class LastExamBoardTribunalMemberException extends ConflictException {
    public LastExamBoardTribunalMemberException(Long examBoardId) {
        super("La mesa de examen " + examBoardId + " no puede quedar sin tribunal: reemplazá al docente en vez de quitarlo");
    }
}
