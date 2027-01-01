package com.red_escuela.backend.academicstructure.exception;

import com.red_escuela.backend.shared.exception.ForbiddenException;

public class CourseEditionDatesRequireDirectionException extends ForbiddenException {

    public CourseEditionDatesRequireDirectionException() {
        super("Solo Dirección puede cambiar las fechas de una comisión aprobada");
    }
}
