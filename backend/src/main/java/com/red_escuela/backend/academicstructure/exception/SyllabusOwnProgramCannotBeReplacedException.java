package com.red_escuela.backend.academicstructure.exception;

import com.red_escuela.backend.academicstructure.domain.SyllabusOwnerReference;
import com.red_escuela.backend.shared.exception.ConflictException;

public class SyllabusOwnProgramCannotBeReplacedException extends ConflictException {
    public SyllabusOwnProgramCannotBeReplacedException(SyllabusOwnerReference owner) {
        super(owner.describe() + " tiene un programa propio y no puede reemplazarlo asociando otro");
    }
}
