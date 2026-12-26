package com.red_escuela.backend.academicstructure.exception;

import com.red_escuela.backend.shared.exception.NotFoundException;

public class SyllabusDraftNotFoundException extends NotFoundException {
    public SyllabusDraftNotFoundException(Long syllabusId) {
        super("El programa " + syllabusId + " no tiene un borrador para publicar");
    }
}
