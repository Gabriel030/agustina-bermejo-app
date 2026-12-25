package com.red_escuela.backend.evaluation.rules;

import java.util.List;

public record AttendanceRuleSet(List<AttendanceRule> rules) {

    public AttendanceRuleSet {
        rules = List.copyOf(rules);
        requireOtherwiseRuleLastAndOnly(rules);
        rules.forEach(AttendanceRuleSet::requireAttendanceContent);
    }

    private static void requireAttendanceContent(AttendanceRule rule) {
        if (!rule.outcome().isAttendance()) {
            throw InvalidGradingRuleSetException.outcomeNotAllowed(rule.name(), "de asistencia");
        }
        rule.conditions().stream()
                .filter(condition -> !condition.kind().isAttendance())
                .findFirst()
                .ifPresent(condition -> {
                    throw InvalidGradingRuleSetException.unknownInstance(rule.name(), new RuleInstance(condition.kind(), 0).label());
                });
    }

    private static void requireOtherwiseRuleLastAndOnly(List<AttendanceRule> rules) {
        if (rules.isEmpty() || !rules.get(rules.size() - 1).isOtherwise()) {
            throw InvalidGradingRuleSetException.missingOtherwiseRule();
        }
        rules.subList(0, rules.size() - 1).stream()
                .filter(AttendanceRule::isOtherwise)
                .findFirst()
                .ifPresent(rule -> {
                    throw InvalidGradingRuleSetException.otherwiseRuleNotLast(rule.name());
                });
    }
}
