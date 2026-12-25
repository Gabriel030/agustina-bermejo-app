package com.red_escuela.backend.academicstructure.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

public record SubjectGradingRuleSetAssignmentResponse(
        @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED, nullable = true) Long gradingRuleSetId,
        int acceptedCount,
        int blockedCount,
        List<SubjectGradingRuleSetAssignmentItem> items) {

    public static SubjectGradingRuleSetAssignmentResponse of(Long gradingRuleSetId, List<SubjectGradingRuleSetAssignmentItem> items) {
        int accepted = (int) items.stream().filter(item -> item.status() != SubjectEvaluationAssignmentStatus.BLOCKED).count();
        return new SubjectGradingRuleSetAssignmentResponse(gradingRuleSetId, accepted, items.size() - accepted, items);
    }
}
