package com.red_escuela.backend.evaluation.rules;

import java.util.List;

public record GradingRule(String name, List<RuleCondition> conditions, RuleOutcome outcome, List<RuleInstance> finalGradeFrom) {

    public boolean isOtherwise() {
        return conditions.isEmpty();
    }

    public boolean holdsFor(GradeSheet sheet) {
        boolean holds = true;
        boolean first = true;
        for (RuleCondition condition : conditions) {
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
