package com.red_escuela.backend.academicstructure.exception;

import com.red_escuela.backend.shared.exception.ConflictException;

public class SyllabusDraftAlreadyExistsException extends ConflictException {
    public SyllabusDraftAlreadyExistsException(Long syllabusId) {
        super("El programa " + syllabusId + " ya tiene un borrador abierto");
    }
}
