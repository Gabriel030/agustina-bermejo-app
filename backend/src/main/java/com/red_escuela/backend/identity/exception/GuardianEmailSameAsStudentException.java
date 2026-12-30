package com.red_escuela.backend.identity.exception;

import com.red_escuela.backend.shared.exception.BadRequestException;

public class GuardianEmailSameAsStudentException extends BadRequestException {
    public GuardianEmailSameAsStudentException() {
        super("El correo del responsable tiene que ser distinto del correo del alumno");
    }
}
