package com.red_escuela.backend.academicstructure.exception;

import com.red_escuela.backend.academicstructure.domain.SyllabusOwnerReference;
import com.red_escuela.backend.shared.exception.ConflictException;

public class SyllabusSourceWithoutProgramException extends ConflictException {
    public SyllabusSourceWithoutProgramException(SyllabusOwnerReference source) {
        super(source.describe() + " no tiene programa para asociar");
    }
}
