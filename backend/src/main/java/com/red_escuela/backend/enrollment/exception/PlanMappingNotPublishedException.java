package com.red_escuela.backend.enrollment.exception;

import com.red_escuela.backend.shared.exception.ConflictException;

public class PlanMappingNotPublishedException extends ConflictException {
    public PlanMappingNotPublishedException(Long fromPlanId, Long toPlanId) {
        super("No hay un mapeo publicado entre el plan " + fromPlanId + " y el plan " + toPlanId);
    }
}
