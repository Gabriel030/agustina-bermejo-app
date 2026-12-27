package com.red_escuela.backend.evaluation.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public record SaveGradingRuleSetDraftRequest(
        @NotBlank @Size(max = 120) String name,
        @NotNull Long revision,
        @NotNull @Size(min = 1, max = 20) List<@NotNull @Valid GradingRuleRequest> rules) {
}
