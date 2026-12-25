package com.red_escuela.backend.evaluation.domain;

import java.util.Optional;

public record GradingRuleDecision(Optional<CourseworkOutcome> outcome, Optional<AppliedGradingRule> appliedRule) {

    public static GradingRuleDecision none() {
        return new GradingRuleDecision(Optional.empty(), Optional.empty());
    }
}
