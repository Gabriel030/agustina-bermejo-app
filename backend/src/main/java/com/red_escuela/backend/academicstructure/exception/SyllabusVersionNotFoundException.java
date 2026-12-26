package com.red_escuela.backend.academicstructure.exception;

import com.red_escuela.backend.shared.exception.NotFoundException;

public class SyllabusVersionNotFoundException extends NotFoundException {
    public SyllabusVersionNotFoundException(Long syllabusId, int versionNumber) {
        super("Versión " + versionNumber + " inexistente en el programa " + syllabusId);
    }
}
