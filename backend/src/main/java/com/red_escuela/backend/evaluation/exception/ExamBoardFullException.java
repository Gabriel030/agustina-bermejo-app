package com.red_escuela.backend.evaluation.exception;

import com.red_escuela.backend.shared.exception.ConflictException;

public class ExamBoardFullException extends ConflictException {
    public ExamBoardFullException(Long examBoardId) {
        super("La mesa de examen " + examBoardId + " no tiene cupo disponible");
    }
}
