package com.red_escuela.backend.academicstructure.exception;

import com.red_escuela.backend.shared.exception.ConflictException;

public class CourseEditionStartLockedByInstallmentsException extends ConflictException {
    public CourseEditionStartLockedByInstallmentsException() {
        super("The course edition has issued installments, its start cannot change");
    }
}
