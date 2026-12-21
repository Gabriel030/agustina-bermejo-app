package com.red_escuela.backend.academicstructure.domain;

import com.red_escuela.backend.shared.exception.NotFoundException;

public class AcademicResolutionNotFoundException extends NotFoundException {
    public AcademicResolutionNotFoundException(Long id) {
        super("Resolución académica no encontrada: " + id);
    }
}
