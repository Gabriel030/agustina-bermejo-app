package com.red_escuela.backend.evaluation.dto;

import com.red_escuela.backend.evaluation.domain.GradingRuleSetSource;
import io.swagger.v3.oas.annotations.media.Schema;

public record SectionGradingRuleSetResponse(
        @Schema(nullable = true) Long gradingRuleSetId,
        String gradingRuleSetName,
        GradingRuleSetSource source,
        @Schema(nullable = true) Integer versionNumber,
        @Schema(nullable = true) Long validFromCycleId) {
}
