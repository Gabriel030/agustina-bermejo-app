package com.red_escuela.backend.enrollment.exception;

import com.red_escuela.backend.shared.exception.BadRequestException;

public class AmbiguousCourseEditionException extends BadRequestException {
    public AmbiguousCourseEditionException(Long courseId) {
        super("El curso " + courseId + " tiene más de una comisión con inscripción abierta "
                + "y no se indicó cuál elegir");
    }
}
