package com.red_escuela.backend.academicstructure.exception;

import com.red_escuela.backend.shared.exception.ConflictException;

public class SyllabusWithoutPublishedVersionException extends ConflictException {
    public SyllabusWithoutPublishedVersionException(Long syllabusId) {
        super("El programa " + syllabusId + " no tiene una versión publicada de la que partir");
    }
}
