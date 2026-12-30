package com.red_escuela.backend.evaluation.exception;

import com.red_escuela.backend.shared.exception.ConflictException;

public class GradingRuleSetNoUpcomingCycleException extends ConflictException {

    private static final String MESSAGE_FORMAT = "No se puede publicar una nueva versión del conjunto de reglas %d porque no hay un próximo ciclo lectivo desde el cual aplicarla";

    private GradingRuleSetNoUpcomingCycleException(Long ruleSetId) {
        super(MESSAGE_FORMAT.formatted(ruleSetId));
    }

    public static GradingRuleSetNoUpcomingCycleException of(Long ruleSetId) {
        return new GradingRuleSetNoUpcomingCycleException(ruleSetId);
    }
}
