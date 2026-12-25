package com.red_escuela.backend.academicstructure.dto;

import io.swagger.v3.oas.annotations.media.Schema;

public record AssignGradingRuleSetRequest(
        @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED, nullable = true) Long gradingRuleSetId) {
}
