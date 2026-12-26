package com.red_escuela.backend.evaluation.rules;

import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

public record GradingRuleSet(List<GradingRule> rules) {

    public GradingRuleSet {
        rules = List.copyOf(rules);
        requireOtherwiseRuleLastAndOnly(rules);
        requireOutcomesOfGradesFamily(rules);
    }

    public List<RuleInstance> referencedInstances() {
        return rules.stream().flatMap(GradingRuleSet::instancesOf).distinct().toList();
    }

    public void validateAgainstMaximumShape() {
        validateAgainst(GradingRuleLimits.MAX_EXAMS, GradingRuleLimits.MAX_COURSEWORK);
    }

    public void validateAgainst(int examsExpected, int courseworkExpected) {
        GradeSheet shape = new GradeSheet(examsExpected, courseworkExpected, Map.of());
        for (GradingRule rule : rules) {
            instancesOf(rule)
                    .filter(instance -> !shape.has(instance))
                    .findFirst()
                    .ifPresent(instance -> {
                        throw InvalidGradingRuleSetException.unknownInstance(rule.name(), instance.label());
                    });
        }
    }

    private static Stream<RuleInstance> instancesOf(GradingRule rule) {
        Stream<RuleInstance> inConditions = rule.conditions().stream().map(RuleCondition::instance);
        return Stream.concat(inConditions, rule.finalGradeFrom().stream());
    }

    private static void requireOutcomesOfGradesFamily(List<GradingRule> rules) {
        rules.stream()
                .filter(rule -> rule.outcome().isAttendance())
                .findFirst()
                .ifPresent(rule -> {
                    throw InvalidGradingRuleSetException.outcomeNotAllowed(rule.name(), "de notas");
                });
    }

    private static void requireOtherwiseRuleLastAndOnly(List<GradingRule> rules) {
        if (rules.isEmpty() || !rules.get(rules.size() - 1).isOtherwise()) {
            throw InvalidGradingRuleSetException.missingOtherwiseRule();
        }
        rules.subList(0, rules.size() - 1).stream()
                .filter(GradingRule::isOtherwise)
                .findFirst()
                .ifPresent(rule -> {
                    throw InvalidGradingRuleSetException.otherwiseRuleNotLast(rule.name());
                });
    }
}
