package com.red_escuela.backend.academicstructure.exception;

import com.red_escuela.backend.shared.exception.BadRequestException;

public class InvalidCourseEditionDatesException extends BadRequestException {
    public InvalidCourseEditionDatesException() {
        super("The course edition cannot end before it starts");
    }
}
