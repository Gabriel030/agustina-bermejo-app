package com.red_escuela.backend.evaluation.domain;

import com.red_escuela.backend.evaluation.rules.GradingRuleSet;

public record ResolvedGradingRuleSet(Long ruleSetVersionId, GradingRuleSet ruleSet) {
}
