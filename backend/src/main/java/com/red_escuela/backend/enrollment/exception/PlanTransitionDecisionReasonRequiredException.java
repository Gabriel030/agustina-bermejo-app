package com.red_escuela.backend.enrollment.exception;

import com.red_escuela.backend.shared.exception.BadRequestException;

public class PlanTransitionDecisionReasonRequiredException extends BadRequestException {
    public PlanTransitionDecisionReasonRequiredException(Long candidateId) {
        super("Falta el motivo para apartarse de la recomendación del candidato " + candidateId);
    }
}
