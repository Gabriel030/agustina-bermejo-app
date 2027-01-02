package com.red_escuela.backend.academicstructure.exception;

import com.red_escuela.backend.shared.exception.ConflictException;

public class CourseSuspensionNotAvailableException extends ConflictException {

    public CourseSuspensionNotAvailableException() {
        super("Solo se suspende una comisión de curso aprobada. Si todavía no está aprobada, se puede eliminar desde la ficha del curso");
    }
}
