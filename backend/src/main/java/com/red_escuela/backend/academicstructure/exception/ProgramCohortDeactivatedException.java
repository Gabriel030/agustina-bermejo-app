package com.red_escuela.backend.academicstructure.exception;

import com.red_escuela.backend.shared.exception.ConflictException;

public class ProgramCohortDeactivatedException extends ConflictException {
    public ProgramCohortDeactivatedException(Long cohortId) {
        super("La cohorte " + cohortId + " está inactiva: reactivala para poder abrirla");
    }
}
