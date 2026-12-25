package com.red_escuela.backend.evaluation.dto;

import com.red_escuela.backend.evaluation.rules.RuleInstanceKind;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record RuleInstanceDto(
        @NotNull RuleInstanceKind kind,
        @NotNull @Min(0) @Max(20) Integer number) {
}
