package com.red_escuela.backend.academicstructure.exception;

import com.red_escuela.backend.shared.exception.NotFoundException;

public class IntermediateTitleNotFoundException extends NotFoundException {
    public IntermediateTitleNotFoundException(Long id) {
        super("Título intermedio no encontrado: " + id);
    }
}
