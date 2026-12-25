package com.red_escuela.backend.evaluation.exception;

import com.red_escuela.backend.shared.exception.ConflictException;

public class GradingRuleSetHasNoDraftException extends ConflictException {

    private static final String MESSAGE_FORMAT = "El conjunto de reglas %d no tiene un borrador para publicar";

    private GradingRuleSetHasNoDraftException(Long ruleSetId) {
        super(MESSAGE_FORMAT.formatted(ruleSetId));
    }

    public static GradingRuleSetHasNoDraftException of(Long ruleSetId) {
        return new GradingRuleSetHasNoDraftException(ruleSetId);
    }
}
