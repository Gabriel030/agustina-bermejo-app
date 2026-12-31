package com.red_escuela.backend.academicstructure.exception;

import com.red_escuela.backend.shared.exception.ConflictException;

public class IdenticalCourseEditionDraftException extends ConflictException {
    public IdenticalCourseEditionDraftException() {
        super("Ya hay una comisión en borrador de este curso con el mismo período y las mismas fechas");
    }
}
