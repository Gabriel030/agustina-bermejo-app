package com.red_escuela.backend.evaluation.rules;

import com.red_escuela.backend.shared.domain.Grade;

import java.util.List;
import java.util.Optional;

public record RuleEvaluation(
        RuleOutcome outcome, Optional<Grade> finalGrade, Optional<GradingRule> appliedRule, List<RuleInstance> missing) {

    public static RuleEvaluation pending(List<RuleInstance> missing) {
        return new RuleEvaluation(RuleOutcome.IN_PROGRESS, Optional.empty(), Optional.empty(), List.copyOf(missing));
    }

    public static RuleEvaluation decided(GradingRule rule, Optional<Grade> finalGrade) {
        return new RuleEvaluation(rule.outcome(), finalGrade, Optional.of(rule), List.of());
    }

    public boolean isPending() {
        return !missing.isEmpty();
    }
}
