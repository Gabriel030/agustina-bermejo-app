package com.red_escuela.backend.evaluation.exception;

import com.red_escuela.backend.shared.exception.ConflictException;

public class GradingRuleSetNotPublishedException extends ConflictException {

    private static final String MESSAGE_FORMAT = "El conjunto de reglas %d todavía no tiene ninguna versión publicada";

    private GradingRuleSetNotPublishedException(Long ruleSetId) {
        super(MESSAGE_FORMAT.formatted(ruleSetId));
    }

    public static GradingRuleSetNotPublishedException of(Long ruleSetId) {
        return new GradingRuleSetNotPublishedException(ruleSetId);
    }
}
