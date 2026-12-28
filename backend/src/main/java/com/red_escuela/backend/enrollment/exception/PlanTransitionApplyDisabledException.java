package com.red_escuela.backend.enrollment.exception;

import com.red_escuela.backend.shared.exception.ConflictException;

public class PlanTransitionApplyDisabledException extends ConflictException {

    public PlanTransitionApplyDisabledException() {
        super("PLAN_TRANSITION_APPLY_DISABLED", "La aplicación de pases de plan está deshabilitada");
    }
}
