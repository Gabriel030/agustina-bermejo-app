package com.red_escuela.backend.enrollment.exception;

import com.red_escuela.backend.shared.exception.ConflictException;

public class PlanTransitionApplyDisabledException extends ConflictException {

    public PlanTransitionApplyDisabledException() {
        super("La aplicación de pases de plan está deshabilitada");
    }
}
