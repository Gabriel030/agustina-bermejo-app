package com.red_escuela.backend.academicstructure.dto;

import com.red_escuela.backend.academicstructure.domain.planmapping.PlanMappingFacts;
import com.red_escuela.backend.academicstructure.domain.planmapping.PlanMappingKind;
import com.red_escuela.backend.academicstructure.domain.planmapping.PlanMappingMergeRule;
import com.red_escuela.backend.academicstructure.domain.planmapping.PlanMappingRow;
import io.swagger.v3.oas.annotations.media.Schema;

public record CurriculumPlanMappingItemResponse(
        @Schema(nullable = true) Long fromSubjectId,
        @Schema(nullable = true) String fromSubjectName,
        @Schema(nullable = true) Long toSubjectId,
        @Schema(nullable = true) String toSubjectName,
        PlanMappingKind kind,
        boolean proposed,
        @Schema(nullable = true) Boolean approvalTransfer,
        boolean carryRegularity,
        @Schema(nullable = true) PlanMappingMergeRule mergeRule,
        @Schema(nullable = true) String notes,
        int approvedStudentCount) {

    public static CurriculumPlanMappingItemResponse from(PlanMappingRow row, PlanMappingFacts facts) {
        String fromSubjectName = row.hasOrigin() ? facts.nameOf(row.fromSubjectId()) : null;
        String toSubjectName = row.hasDestination() ? facts.nameOf(row.toSubjectId()) : null;
        int approvedStudentCount = row.hasOrigin() ? facts.approvalsOf(row.fromSubjectId()) : 0;
        return new CurriculumPlanMappingItemResponse(row.fromSubjectId(), fromSubjectName, row.toSubjectId(), toSubjectName,
                row.kind(), row.proposed(), row.approvalTransfer(), row.carryRegularity(), row.mergeRule(), row.notes(), approvedStudentCount);
    }
}
