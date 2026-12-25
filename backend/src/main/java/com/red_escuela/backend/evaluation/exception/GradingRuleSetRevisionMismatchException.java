package com.red_escuela.backend.evaluation.exception;

import com.red_escuela.backend.shared.exception.ConflictException;
import org.springframework.orm.ObjectOptimisticLockingFailureException;

public class GradingRuleSetRevisionMismatchException extends ConflictException {

    private static final String MESSAGE_FORMAT = "El conjunto de reglas %d cambió desde que se leyó";

    private GradingRuleSetRevisionMismatchException(Long ruleSetId, Throwable cause) {
        super(MESSAGE_FORMAT.formatted(ruleSetId), cause);
    }

    public static GradingRuleSetRevisionMismatchException of(Long ruleSetId) {
        return new GradingRuleSetRevisionMismatchException(ruleSetId, null);
    }

    public static GradingRuleSetRevisionMismatchException of(Long ruleSetId, ObjectOptimisticLockingFailureException cause) {
        return new GradingRuleSetRevisionMismatchException(ruleSetId, cause);
    }
}
