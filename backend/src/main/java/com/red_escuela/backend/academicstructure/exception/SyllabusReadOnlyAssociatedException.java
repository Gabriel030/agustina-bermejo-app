package com.red_escuela.backend.academicstructure.exception;

import com.red_escuela.backend.academicstructure.domain.SyllabusOwnerReference;
import com.red_escuela.backend.shared.exception.ConflictException;

public class SyllabusReadOnlyAssociatedException extends ConflictException {
    public SyllabusReadOnlyAssociatedException(SyllabusOwnerReference owner, Long syllabusId) {
        super(owner.describe() + " usa el programa " + syllabusId + " de otro origen y solo puede verlo");
    }
}
