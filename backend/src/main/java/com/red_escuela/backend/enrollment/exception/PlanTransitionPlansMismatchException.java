package com.red_escuela.backend.enrollment.exception;

import com.red_escuela.backend.shared.exception.BadRequestException;

public class PlanTransitionPlansMismatchException extends BadRequestException {
    public PlanTransitionPlansMismatchException(Long fromPlanId, Long toPlanId) {
        super("El plan " + toPlanId + " no es la versión siguiente del plan " + fromPlanId + " de la misma carrera");
    }
}
