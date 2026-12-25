package com.red_escuela.backend.evaluation.rules;

import com.red_escuela.backend.shared.domain.Grade;

public record RuleCondition(Connector connector, RuleInstance instance, ComparisonOperator operator, Grade threshold) {

    public boolean holdsFor(GradeSheet sheet) {
        Grade value = sheet.gradeOf(instance).orElseThrow();
        return operator.holds(value, threshold);
    }
}
