package com.red_escuela.backend.evaluation.rules;

public final class AttendanceRuleSetEvaluator {

    public AttendanceEvaluation evaluate(AttendanceRuleSet ruleSet, AttendanceSheet sheet) {
        AttendanceRule applied = ruleSet.rules().stream()
                .filter(rule -> !isOverriddenByReinstatement(rule, sheet))
                .filter(rule -> rule.holdsFor(sheet))
                .findFirst()
                .orElseThrow();
        return new AttendanceEvaluation(applied.outcome(), applied);
    }

    private static boolean isOverriddenByReinstatement(AttendanceRule rule, AttendanceSheet sheet) {
        return sheet.reinstated() && rule.outcome() == RuleOutcome.FREE;
    }
}
