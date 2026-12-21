package com.red_escuela.backend.academicstructure.exception;

import com.red_escuela.backend.shared.exception.BadRequestException;

public class AcademicResolutionSelfReferenceException extends BadRequestException {
    public AcademicResolutionSelfReferenceException(Long id) {
        super("Una resolución no puede derogar ni rectificarse a sí misma: " + id);
    }
}
