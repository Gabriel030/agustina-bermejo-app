package com.red_escuela.backend.evaluation.exception;

import com.red_escuela.backend.shared.exception.ConflictException;

public class ExamBoardCapacityBelowRegisteredException extends ConflictException {
    public ExamBoardCapacityBelowRegisteredException(Long examBoardId, int capacity, long registered) {
        super("La mesa de examen " + examBoardId + " tiene " + registered + " inscriptos: el cupo no puede ser menor (" + capacity + ")");
    }
}
