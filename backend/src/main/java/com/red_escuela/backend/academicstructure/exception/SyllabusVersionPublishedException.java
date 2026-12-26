package com.red_escuela.backend.academicstructure.exception;

import com.red_escuela.backend.shared.exception.ConflictException;

public class SyllabusVersionPublishedException extends ConflictException {
    public SyllabusVersionPublishedException(int versionNumber) {
        super("La versión " + versionNumber + " ya está publicada y no se puede modificar");
    }
}
