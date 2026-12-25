package com.red_escuela.backend.academicstructure.exception;

import com.red_escuela.backend.shared.exception.ConflictException;

public class GradingRuleSetIncompatibleWithSchemeException extends ConflictException {

    private static final String MESSAGE_FORMAT = "El conjunto de reglas %d usa instancias que el esquema de evaluación vigente no tiene";

    private GradingRuleSetIncompatibleWithSchemeException(Long gradingRuleSetId) {
        super(MESSAGE_FORMAT.formatted(gradingRuleSetId));
    }

    public static GradingRuleSetIncompatibleWithSchemeException of(Long gradingRuleSetId) {
        return new GradingRuleSetIncompatibleWithSchemeException(gradingRuleSetId);
    }
}
