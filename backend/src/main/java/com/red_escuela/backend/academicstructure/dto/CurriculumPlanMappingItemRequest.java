package com.red_escuela.backend.academicstructure.dto;

import com.red_escuela.backend.academicstructure.domain.planmapping.PlanMappingKind;
import com.red_escuela.backend.academicstructure.domain.planmapping.PlanMappingMergeRule;
import com.red_escuela.backend.academicstructure.domain.planmapping.PlanMappingRow;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CurriculumPlanMappingItemRequest(
        @Schema(nullable = true) Long fromSubjectId,
        @Schema(nullable = true) Long toSubjectId,
        @NotNull PlanMappingKind kind,
        boolean proposed,
        @Schema(nullable = true) Boolean approvalTransfer,
        @Schema(nullable = true) Boolean carryRegularity,
        @Schema(nullable = true) PlanMappingMergeRule mergeRule,
        @Schema(nullable = true) @Size(max = 500) String notes) {

    public PlanMappingRow toRow() {
        return PlanMappingRow.declared(fromSubjectId, toSubjectId, kind, proposed, approvalTransfer, carryRegularity, mergeRule,
                notes);
    }
}
