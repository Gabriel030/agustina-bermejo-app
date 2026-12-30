package com.red_escuela.backend.evaluation.dto;

import com.red_escuela.backend.evaluation.rules.Connector;
import com.red_escuela.backend.evaluation.rules.RuleOutcome;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public record GradingRuleRequest(
        @NotBlank @Size(max = 120) String name,
        @NotNull Connector connector,
        @NotNull RuleOutcome outcome,
        @NotNull @Size(max = 10) List<@NotNull @Valid RuleConditionDto> conditions,
        @NotNull @Size(max = 24) List<@NotNull @Valid RuleInstanceDto> finalGradeFrom) {
}
