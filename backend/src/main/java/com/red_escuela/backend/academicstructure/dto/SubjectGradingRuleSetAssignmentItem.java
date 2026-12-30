package com.red_escuela.backend.academicstructure.dto;

import com.red_escuela.backend.academicstructure.domain.GradingRuleSetAssignmentBlockReason;
import com.red_escuela.backend.academicstructure.entity.Subject;
import io.swagger.v3.oas.annotations.media.Schema;

public record SubjectGradingRuleSetAssignmentItem(
        Long subjectId,
        @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED, nullable = true) String subjectCode,
        @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED, nullable = true) String subjectName,
        @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED, nullable = true) Long previousGradingRuleSetId,
        SubjectEvaluationAssignmentStatus status,
        @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED, nullable = true) GradingRuleSetAssignmentBlockReason reason) {

    public static SubjectGradingRuleSetAssignmentItem notFound(Long subjectId) {
        return new SubjectGradingRuleSetAssignmentItem(subjectId, null, null, null, SubjectEvaluationAssignmentStatus.BLOCKED,
                GradingRuleSetAssignmentBlockReason.SUBJECT_NOT_FOUND);
    }

    public static SubjectGradingRuleSetAssignmentItem blocked(Subject subject, GradingRuleSetAssignmentBlockReason reason) {
        return of(subject, SubjectEvaluationAssignmentStatus.BLOCKED, reason);
    }

    public static SubjectGradingRuleSetAssignmentItem assignable(Subject subject) {
        return of(subject, SubjectEvaluationAssignmentStatus.ASSIGNABLE, null);
    }

    public SubjectGradingRuleSetAssignmentItem assigned() {
        return new SubjectGradingRuleSetAssignmentItem(subjectId, subjectCode, subjectName, previousGradingRuleSetId,
                SubjectEvaluationAssignmentStatus.ASSIGNED, null);
    }

    public boolean isAssignable() {
        return status == SubjectEvaluationAssignmentStatus.ASSIGNABLE;
    }

    private static SubjectGradingRuleSetAssignmentItem of(Subject subject, SubjectEvaluationAssignmentStatus status,
                                                         GradingRuleSetAssignmentBlockReason reason) {
        return new SubjectGradingRuleSetAssignmentItem(subject.getId(), subject.getCode(), subject.getName(),
                subject.getGradingRuleSetId(), status, reason);
    }
}
