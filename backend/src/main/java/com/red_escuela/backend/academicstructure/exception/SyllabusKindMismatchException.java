package com.red_escuela.backend.academicstructure.exception;

import com.red_escuela.backend.academicstructure.domain.SyllabusOwnerReference;
import com.red_escuela.backend.shared.exception.BadRequestException;

public class SyllabusKindMismatchException extends BadRequestException {
    public SyllabusKindMismatchException(SyllabusOwnerReference owner, Long syllabusId) {
        super("El programa " + syllabusId + " no es de la misma clase que " + owner.describe());
    }
}
