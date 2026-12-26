package com.red_escuela.backend.academicstructure.exception;

import com.red_escuela.backend.shared.exception.ConflictException;

public class ProgramCohortHasEnrollmentsException extends ConflictException {
    public ProgramCohortHasEnrollmentsException(Long cohortId) {
        super("La cohorte " + cohortId + " ya tiene inscripciones: no se pueden cambiar sus fechas");
    }
}
