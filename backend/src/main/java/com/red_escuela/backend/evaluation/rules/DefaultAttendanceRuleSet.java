package com.red_escuela.backend.evaluation.rules;

import com.red_escuela.backend.shared.domain.Percentage;

import java.math.BigDecimal;
import java.util.List;

public final class DefaultAttendanceRuleSet {

    private static final Percentage DEFAULT_MAX_ABSENCE = Percentage.ofPoints(new BigDecimal("25"));

    private DefaultAttendanceRuleSet() {
    }

    public static AttendanceRuleSet systemTemplate() {
        return of(DEFAULT_MAX_ABSENCE);
    }

    public static AttendanceRuleSet of(Percentage maxAbsence) {
        AttendanceCondition aboveLimit = new AttendanceCondition(
                Connector.AND, RuleInstanceKind.ABSENCE_TOTAL, ComparisonOperator.GREATER, maxAbsence);
        AttendanceRule free = new AttendanceRule("Supera el máximo de inasistencias", List.of(aboveLimit), RuleOutcome.FREE);
        AttendanceRule regular = new AttendanceRule("Regular", List.of(), RuleOutcome.REGULAR);
        return new AttendanceRuleSet(List.of(free, regular));
    }
}
