package com.red_escuela.backend.academicstructure.exception;

import com.red_escuela.backend.shared.exception.ConflictException;

public class CourseEditionAlreadyStartedException extends ConflictException {
    public CourseEditionAlreadyStartedException() {
        super("The course edition already started, its start cannot change");
    }
}
