package com.red_escuela.backend.evaluation.exception;

import com.red_escuela.backend.shared.exception.BadRequestException;

public class GradePublicationSlotIncompleteException extends BadRequestException {
    public GradePublicationSlotIncompleteException() {
        super("Faltan datos de la evaluación: comisión, tipo y número");
    }
}
