package com.red_escuela.backend.evaluation.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.red_escuela.backend.evaluation.rules.ComparisonOperator;
import com.red_escuela.backend.shared.domain.Grade;
import com.red_escuela.backend.shared.domain.Percentage;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;

public record RuleConditionDto(
        @NotNull @Valid RuleInstanceDto instance,
        @NotNull ComparisonOperator operator,
        @Schema(nullable = true, requiredMode = Schema.RequiredMode.NOT_REQUIRED) Grade threshold,
        @Schema(nullable = true, requiredMode = Schema.RequiredMode.NOT_REQUIRED) Percentage thresholdPercent) {

    @JsonIgnore
    @Schema(hidden = true)
    @AssertTrue
    public boolean isExactlyOneThresholdPresent() {
        return (threshold == null) != (thresholdPercent == null);
    }
}
