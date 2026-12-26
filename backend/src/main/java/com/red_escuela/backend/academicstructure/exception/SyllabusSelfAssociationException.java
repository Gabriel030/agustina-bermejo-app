package com.red_escuela.backend.academicstructure.exception;

import com.red_escuela.backend.academicstructure.domain.SyllabusOwnerReference;
import com.red_escuela.backend.shared.exception.BadRequestException;

public class SyllabusSelfAssociationException extends BadRequestException {
    public SyllabusSelfAssociationException(SyllabusOwnerReference owner) {
        super(owner.describe() + " no puede asociarse a su propio programa");
    }
}
