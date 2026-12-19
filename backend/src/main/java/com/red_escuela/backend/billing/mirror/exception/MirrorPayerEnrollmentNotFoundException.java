package com.red_escuela.backend.billing.mirror.exception;

import com.red_escuela.backend.shared.exception.NotFoundException;

public class MirrorPayerEnrollmentNotFoundException extends NotFoundException {

    public MirrorPayerEnrollmentNotFoundException(String programName) {
        super("El alumno no tiene inscripción en la carrera " + programName);
    }
}
