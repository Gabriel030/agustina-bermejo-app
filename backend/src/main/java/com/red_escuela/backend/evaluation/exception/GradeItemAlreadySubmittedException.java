package com.red_escuela.backend.evaluation.exception;

import com.red_escuela.backend.shared.exception.ConflictException;

public class GradeItemAlreadySubmittedException extends ConflictException {
    public GradeItemAlreadySubmittedException(String type, Integer sequenceNumber) {
        super("La nota " + type + " " + sequenceNumber + " ya está pendiente de autorización");
    }
}
