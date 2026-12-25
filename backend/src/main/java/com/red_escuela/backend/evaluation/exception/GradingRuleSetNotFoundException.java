package com.red_escuela.backend.evaluation.exception;

import com.red_escuela.backend.shared.exception.NotFoundException;

public class GradingRuleSetNotFoundException extends NotFoundException {

    private static final String MESSAGE_FORMAT = "No existe el conjunto de reglas %d";

    private GradingRuleSetNotFoundException(Long ruleSetId) {
        super(MESSAGE_FORMAT.formatted(ruleSetId));
    }

    public static GradingRuleSetNotFoundException of(Long ruleSetId) {
        return new GradingRuleSetNotFoundException(ruleSetId);
    }
}
