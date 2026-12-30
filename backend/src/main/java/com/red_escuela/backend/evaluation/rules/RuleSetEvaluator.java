package com.red_escuela.backend.evaluation.rules;

import com.red_escuela.backend.shared.domain.Grade;

import java.util.List;
import java.util.Optional;

public final class RuleSetEvaluator {

    public RuleEvaluation evaluate(GradingRuleSet ruleSet, GradeSheet sheet) {
        ruleSet.validateAgainst(sheet.examsExpected(), sheet.courseworkExpected());
        List<RuleInstance> missing = missingInstances(ruleSet, sheet);
        if (!missing.isEmpty()) {
            return RuleEvaluation.pending(missing);
        }
        GradingRule applied = ruleSet.rules().stream()
                .filter(rule -> rule.holdsFor(sheet))
                .findFirst()
                .orElseThrow();
        return RuleEvaluation.decided(applied, finalGradeOf(applied, sheet));
    }

    private static List<RuleInstance> missingInstances(GradingRuleSet ruleSet, GradeSheet sheet) {
        return ruleSet.referencedInstances().stream()
                .flatMap(instance -> sheet.missingFor(instance).stream())
                .distinct()
                .toList();
    }

    private static Optional<Grade> finalGradeOf(GradingRule rule, GradeSheet sheet) {
        if (rule.finalGradeFrom().isEmpty()) {
            return Optional.empty();
        }
        List<Grade> grades = rule.finalGradeFrom().stream()
                .map(instance -> sheet.gradeOf(instance).orElseThrow())
                .toList();
        return Grade.average(grades);
    }
}
