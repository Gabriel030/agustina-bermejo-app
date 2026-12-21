package com.red_escuela.backend.enrollment.exception;

import com.red_escuela.backend.shared.exception.ConflictException;

public class RegistrantNotProspectException extends ConflictException {
    public RegistrantNotProspectException(Long registrantId) {
        super("El inscripto " + registrantId + " ya es alumno confirmado y no puede pasar al embudo de interesados");
    }
}
