package com.red_escuela.backend.evaluation.dto;

import com.red_escuela.backend.evaluation.entity.ClosureFinalCondition;
import com.red_escuela.backend.evaluation.rules.RuleOutcome;
import io.swagger.v3.oas.annotations.media.Schema;

import com.red_escuela.backend.shared.domain.Grade;
import java.util.List;

public record GradingRuleSimulationResponse(
        boolean pending,
        RuleOutcome outcome,
        @Schema(nullable = true, requiredMode = Schema.RequiredMode.NOT_REQUIRED) ClosureFinalCondition condition,
        @Schema(nullable = true, requiredMode = Schema.RequiredMode.NOT_REQUIRED) Grade finalGrade,
        @Schema(nullable = true, requiredMode = Schema.RequiredMode.NOT_REQUIRED) String appliedRuleName,
        List<String> missing) {
}
