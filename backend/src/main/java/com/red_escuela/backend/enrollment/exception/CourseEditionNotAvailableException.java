package com.red_escuela.backend.enrollment.exception;

import com.red_escuela.backend.shared.exception.BadRequestException;

public class CourseEditionNotAvailableException extends BadRequestException {
    public CourseEditionNotAvailableException(Long courseId, Long editionId) {
        super("La comisión " + editionId + " no está disponible para el curso " + courseId);
    }
}
