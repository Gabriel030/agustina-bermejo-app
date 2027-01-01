package com.red_escuela.backend.academicstructure.exception;

import com.red_escuela.backend.shared.exception.ConflictException;

public class CourseEditionCapacityBelowEnrolledException extends ConflictException {
    public CourseEditionCapacityBelowEnrolledException(long enrolled) {
        super("The capacity cannot be lower than the " + enrolled + " occupied seats");
    }
}
