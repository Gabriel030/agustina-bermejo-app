package com.red_escuela.backend.evaluation.exception;

import com.red_escuela.backend.shared.exception.ConflictException;

public class GradingRuleSetRetiredException extends ConflictException {

    private static final String MESSAGE_FORMAT = "El conjunto de reglas %d está dado de baja";

    private GradingRuleSetRetiredException(Long ruleSetId) {
        super(MESSAGE_FORMAT.formatted(ruleSetId));
    }

    public static GradingRuleSetRetiredException of(Long ruleSetId) {
        return new GradingRuleSetRetiredException(ruleSetId);
    }
}
