package com.red_escuela.backend.academicstructure.exception;

import com.red_escuela.backend.shared.exception.ForbiddenException;

public class SubjectDebtBlockChangeForbiddenException extends ForbiddenException {

    public SubjectDebtBlockChangeForbiddenException() {
        super("Solo Dirección puede cambiar el bloqueo por deuda de una materia");
    }
}
