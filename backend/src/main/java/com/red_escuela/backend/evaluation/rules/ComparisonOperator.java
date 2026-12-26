package com.red_escuela.backend.evaluation.rules;

import com.red_escuela.backend.shared.domain.Grade;
import com.red_escuela.backend.shared.domain.Percentage;

import java.util.function.IntPredicate;

public enum ComparisonOperator {
    GREATER_OR_EQUAL(comparison -> comparison >= 0),
    GREATER(comparison -> comparison > 0),
    LESS_OR_EQUAL(comparison -> comparison <= 0),
    LESS(comparison -> comparison < 0),
    EQUAL(comparison -> comparison == 0);

    private final IntPredicate acceptsComparison;

    ComparisonOperator(IntPredicate acceptsComparison) {
        this.acceptsComparison = acceptsComparison;
    }

    public boolean holds(Grade value, Grade threshold) {
        return acceptsComparison.test(value.compareTo(threshold));
    }

    public boolean holds(Percentage value, Percentage threshold) {
        return acceptsComparison.test(value.fraction().compareTo(threshold.fraction()));
    }
}
