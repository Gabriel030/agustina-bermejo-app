package com.red_escuela.backend.academicstructure.dto;

import java.util.List;

public record SubjectEvaluationAssignmentResponse(
        Long evaluationSchemeId,
        int acceptedCount,
        int blockedCount,
        List<SubjectEvaluationAssignmentItem> items) {

    public static SubjectEvaluationAssignmentResponse of(Long evaluationSchemeId, List<SubjectEvaluationAssignmentItem> items) {
        int accepted = (int) items.stream().filter(item -> item.status() != SubjectEvaluationAssignmentStatus.BLOCKED).count();
        return new SubjectEvaluationAssignmentResponse(evaluationSchemeId, accepted, items.size() - accepted, items);
    }
}
