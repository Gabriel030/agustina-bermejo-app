package com.red_escuela.backend.academicstructure.exception;

import com.red_escuela.backend.shared.exception.BadRequestException;

public class CourseEditionDatesNotAllowedException extends BadRequestException {
    public CourseEditionDatesNotAllowedException() {
        super("Only course offering cycles have their own dates");
    }
}
