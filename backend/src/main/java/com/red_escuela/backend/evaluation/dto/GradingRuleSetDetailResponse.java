package com.red_escuela.backend.evaluation.dto;

import com.red_escuela.backend.evaluation.entity.GradingRuleFamily;
import com.red_escuela.backend.evaluation.entity.GradingRuleSetStatus;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;

public record GradingRuleSetDetailResponse(
        Long id,
        String name,
        GradingRuleFamily family,
        GradingRuleSetStatus status,
        Long revision,
        Long createdById,
        LocalDateTime createdAt,
        Long updatedById,
        LocalDateTime updatedAt,
        @Schema(nullable = true) GradingRuleSetVersionResponse publishedVersion,
        @Schema(nullable = true) GradingRuleSetVersionResponse draftVersion) {
}
