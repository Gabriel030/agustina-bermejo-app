package com.red_escuela.backend.academicstructure.exception;

import com.red_escuela.backend.shared.exception.UnprocessableEntityException;

public class InvalidIntermediateTitleValidityException extends UnprocessableEntityException {
    public InvalidIntermediateTitleValidityException() {
        super("La vigencia del título intermedio termina antes de empezar");
    }
}
