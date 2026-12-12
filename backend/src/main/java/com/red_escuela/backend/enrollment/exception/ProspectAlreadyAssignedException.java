package com.red_escuela.backend.enrollment.exception;

import com.red_escuela.backend.shared.exception.ConflictException;

public class ProspectAlreadyAssignedException extends ConflictException {
    public ProspectAlreadyAssignedException(Long studentId) {
        super("El interesado " + studentId + " ya tiene responsable");
    }
}
