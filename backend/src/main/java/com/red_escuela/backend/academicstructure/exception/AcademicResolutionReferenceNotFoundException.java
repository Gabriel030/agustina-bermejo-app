package com.red_escuela.backend.academicstructure.exception;

import com.red_escuela.backend.shared.exception.BadRequestException;

public class AcademicResolutionReferenceNotFoundException extends BadRequestException {
    public AcademicResolutionReferenceNotFoundException(Long id) {
        super("La resolución referenciada no existe: " + id);
    }
}
