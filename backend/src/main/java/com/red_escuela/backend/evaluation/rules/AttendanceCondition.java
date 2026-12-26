package com.red_escuela.backend.evaluation.rules;

import com.red_escuela.backend.shared.domain.Percentage;

public record AttendanceCondition(Connector connector, RuleInstanceKind kind, ComparisonOperator operator, Percentage threshold) {

    public boolean holdsFor(AttendanceSheet sheet) {
        return operator.holds(sheet.valueOf(kind), threshold);
    }
}
