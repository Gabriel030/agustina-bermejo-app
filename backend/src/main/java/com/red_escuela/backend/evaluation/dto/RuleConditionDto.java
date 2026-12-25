package com.red_escuela.backend.evaluation.dto;

import com.red_escuela.backend.evaluation.rules.ComparisonOperator;
import com.red_escuela.backend.shared.domain.Grade;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

public record RuleConditionDto(
        @NotNull @Valid RuleInstanceDto instance,
        @NotNull ComparisonOperator operator,
        @NotNull Grade threshold) {
}
