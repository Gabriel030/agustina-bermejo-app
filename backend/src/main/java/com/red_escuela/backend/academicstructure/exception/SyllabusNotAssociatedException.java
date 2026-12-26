package com.red_escuela.backend.academicstructure.exception;

import com.red_escuela.backend.academicstructure.domain.SyllabusOwnerReference;
import com.red_escuela.backend.shared.exception.ConflictException;

public class SyllabusNotAssociatedException extends ConflictException {
    public SyllabusNotAssociatedException(SyllabusOwnerReference owner) {
        super(owner.describe() + " no tiene un programa asociado de otro origen");
    }
}
