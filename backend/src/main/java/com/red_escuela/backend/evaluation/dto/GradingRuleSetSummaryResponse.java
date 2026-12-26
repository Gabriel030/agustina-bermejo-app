package com.red_escuela.backend.evaluation.dto;

import com.red_escuela.backend.evaluation.entity.GradingRuleFamily;
import com.red_escuela.backend.evaluation.entity.GradingRuleSetStatus;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;

public record GradingRuleSetSummaryResponse(
        @Schema(nullable = true) Long id,
        String name,
        boolean systemDefault,
        GradingRuleSetStatus status,
        @Schema(nullable = true) Integer publishedVersionNumber,
        @Schema(nullable = true) Integer draftVersionNumber,
        @Schema(nullable = true) LocalDateTime updatedAt,
        @Schema(nullable = true) Long updatedById,
        GradingRuleFamily family) {
}
