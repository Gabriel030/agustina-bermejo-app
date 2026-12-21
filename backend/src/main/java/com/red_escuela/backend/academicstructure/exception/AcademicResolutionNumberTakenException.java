package com.red_escuela.backend.academicstructure.exception;

import com.red_escuela.backend.shared.exception.ConflictException;

public class AcademicResolutionNumberTakenException extends ConflictException {
    public AcademicResolutionNumberTakenException(String issuer, String number) {
        super("Ya existe la resolución " + number + " de " + issuer);
    }
}
