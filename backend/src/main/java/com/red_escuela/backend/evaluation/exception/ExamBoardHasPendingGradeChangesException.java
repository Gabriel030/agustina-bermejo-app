package com.red_escuela.backend.evaluation.exception;

import com.red_escuela.backend.shared.exception.ConflictException;

public class ExamBoardHasPendingGradeChangesException extends ConflictException {
    public ExamBoardHasPendingGradeChangesException(Long examBoardId) {
        super("La mesa de examen " + examBoardId + " tiene notas pendientes de autorizar: no se puede cerrar el acta");
    }
}
