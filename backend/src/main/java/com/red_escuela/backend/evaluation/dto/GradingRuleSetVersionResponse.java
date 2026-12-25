package com.red_escuela.backend.evaluation.dto;

import com.red_escuela.backend.evaluation.entity.GradingRuleSetVersionState;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;
import java.util.List;

public record GradingRuleSetVersionResponse(
        int number,
        GradingRuleSetVersionState state,
        @Schema(nullable = true) LocalDateTime publishedAt,
        @Schema(nullable = true) Long publishedById,
        @Schema(nullable = true) Long validFromCycleId,
        List<GradingRuleResponse> rules) {
}
