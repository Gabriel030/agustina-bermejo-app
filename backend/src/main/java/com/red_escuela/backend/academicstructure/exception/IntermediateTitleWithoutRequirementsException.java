package com.red_escuela.backend.academicstructure.exception;

import com.red_escuela.backend.shared.exception.UnprocessableEntityException;

public class IntermediateTitleWithoutRequirementsException extends UnprocessableEntityException {
    public IntermediateTitleWithoutRequirementsException() {
        super("El título intermedio debe exigir al menos una materia o un mínimo de créditos");
    }
}
