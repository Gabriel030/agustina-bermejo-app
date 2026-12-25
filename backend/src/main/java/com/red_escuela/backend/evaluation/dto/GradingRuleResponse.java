package com.red_escuela.backend.evaluation.dto;

import com.red_escuela.backend.evaluation.rules.Connector;
import com.red_escuela.backend.evaluation.rules.RuleOutcome;

import java.util.List;

public record GradingRuleResponse(
        int position,
        String name,
        Connector connector,
        RuleOutcome outcome,
        boolean otherwise,
        List<RuleConditionDto> conditions,
        List<RuleInstanceDto> finalGradeFrom) {
}
