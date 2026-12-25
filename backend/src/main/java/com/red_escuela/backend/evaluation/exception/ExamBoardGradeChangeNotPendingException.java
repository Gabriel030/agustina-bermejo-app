package com.red_escuela.backend.evaluation.exception;

import com.red_escuela.backend.shared.exception.ConflictException;

public class ExamBoardGradeChangeNotPendingException extends ConflictException {
    public ExamBoardGradeChangeNotPendingException(Long changeId) {
        super("El cambio de nota " + changeId + " ya no está pendiente de autorizar");
    }
}
