package com.red_escuela.backend.academicstructure.dto;

import io.swagger.v3.oas.annotations.media.Schema;

public record GradingRuleSetAssignmentResponse(
        Long targetId,
        @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED, nullable = true) Long gradingRuleSetId,
        @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED, nullable = true) Long previousGradingRuleSetId) {
}
