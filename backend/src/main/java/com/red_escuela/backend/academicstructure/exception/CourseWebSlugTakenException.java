package com.red_escuela.backend.academicstructure.exception;

import com.red_escuela.backend.shared.exception.ConflictException;

public class CourseWebSlugTakenException extends ConflictException {
    public CourseWebSlugTakenException(String slug) {
        super("Otro curso ya usa la dirección de página " + slug);
    }
}
