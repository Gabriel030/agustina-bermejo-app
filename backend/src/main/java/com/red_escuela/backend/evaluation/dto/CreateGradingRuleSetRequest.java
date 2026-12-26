package com.red_escuela.backend.evaluation.dto;

import com.red_escuela.backend.evaluation.entity.GradingRuleFamily;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateGradingRuleSetRequest(
        @NotBlank @Size(max = 120) String name,
        @Schema(nullable = true, requiredMode = Schema.RequiredMode.NOT_REQUIRED) Long copyOf,
        @Schema(nullable = true, requiredMode = Schema.RequiredMode.NOT_REQUIRED) Boolean fromSystemDefault,
        @Schema(nullable = true, requiredMode = Schema.RequiredMode.NOT_REQUIRED) GradingRuleFamily family) {
}
