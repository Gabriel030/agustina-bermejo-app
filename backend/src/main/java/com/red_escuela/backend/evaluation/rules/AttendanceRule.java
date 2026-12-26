package com.red_escuela.backend.evaluation.rules;

import java.util.List;

public record AttendanceRule(String name, List<AttendanceCondition> conditions, RuleOutcome outcome) {

    public AttendanceRule {
        conditions = List.copyOf(conditions);
    }

    public boolean isOtherwise() {
        return conditions.isEmpty();
    }

    public boolean holdsFor(AttendanceSheet sheet) {
        boolean holds = true;
        boolean first = true;
        for (AttendanceCondition condition : conditions) {
            boolean conditionHolds = condition.holdsFor(sheet);
            holds = first ? conditionHolds : combine(condition.connector(), holds, conditionHolds);
            first = false;
        }
        return holds;
    }

    private static boolean combine(Connector connector, boolean accumulated, boolean next) {
        return connector == Connector.OR ? accumulated || next : accumulated && next;
    }
}
