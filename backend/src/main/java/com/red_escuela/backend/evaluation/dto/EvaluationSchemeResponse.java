package com.red_escuela.backend.evaluation.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import com.red_escuela.backend.shared.domain.Grade;

import com.red_escuela.backend.evaluation.entity.EvaluationScheme;

public record EvaluationSchemeResponse(
        Long id, String name, Integer examCountExpected, Boolean hasFinal, Double finalWeight,
        String aggregationMethod, BigDecimal minRegularGrade, BigDecimal minApprovalGrade,
        @Schema(nullable = true) BigDecimal promotionMinGrade, String notes, boolean inUse,
        @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) Integer recoveryQuota,
        @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) Integer tpCountExpected) {

    public static EvaluationSchemeResponse from(EvaluationScheme scheme, boolean inUse) {
        return new EvaluationSchemeResponse(
                scheme.getId(), scheme.getName(), scheme.getExamCountExpected(), scheme.getHasFinal(),
                scheme.getFinalWeight(),
                scheme.getAggregationMethod() == null ? null : scheme.getAggregationMethod().name(),
                Grade.valueOrNull(scheme.getMinRegularGrade()), Grade.valueOrNull(scheme.getMinApprovalGrade()),
                Grade.valueOrNull(scheme.getPromotionMinGrade()),
                scheme.getNotes(), inUse, scheme.getRecoveryQuota(), scheme.getTpCountExpected());
    }
}
