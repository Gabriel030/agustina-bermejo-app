package com.red_escuela.backend.academicstructure.dto;

import com.red_escuela.backend.academicstructure.domain.planmapping.PlanMappingFacts;
import com.red_escuela.backend.academicstructure.domain.planmapping.PlanMappingStatus;
import com.red_escuela.backend.academicstructure.domain.planmapping.PlanMappingValidation;
import com.red_escuela.backend.academicstructure.entity.CurriculumPlan;
import com.red_escuela.backend.academicstructure.entity.CurriculumPlanMapping;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDateTime;
import java.util.List;

public record CurriculumPlanMappingResponse(
        Long id,
        Long fromPlanId,
        Long toPlanId,
        PlanMappingPlanResponse fromPlan,
        PlanMappingPlanResponse toPlan,
        int version,
        PlanMappingStatus status,
        LocalDateTime createdAt,
        @Schema(nullable = true) Long publishedById,
        @Schema(nullable = true) LocalDateTime publishedAt,
        @Schema(nullable = true, requiredMode = Schema.RequiredMode.NOT_REQUIRED) Long submittedById,
        @Schema(nullable = true, requiredMode = Schema.RequiredMode.NOT_REQUIRED) LocalDateTime submittedAt,
        @Schema(nullable = true, requiredMode = Schema.RequiredMode.NOT_REQUIRED) Long returnedById,
        @Schema(nullable = true, requiredMode = Schema.RequiredMode.NOT_REQUIRED) LocalDateTime returnedAt,
        @Schema(nullable = true, requiredMode = Schema.RequiredMode.NOT_REQUIRED) String returnedNotes,
        List<CurriculumPlanMappingItemResponse> items,
        @Schema(nullable = true) PlanMappingValidationResponse validation,
        @Schema(nullable = true) String validationSnapshot,
        boolean outdated) {

    public static CurriculumPlanMappingResponse from(CurriculumPlanMapping mapping, CurriculumPlan fromPlan,
                                                     CurriculumPlan toPlan, PlanMappingFacts facts,
                                                     PlanMappingValidation validation) {
        List<CurriculumPlanMappingItemResponse> items = mapping.rows().stream()
                .map(row -> CurriculumPlanMappingItemResponse.from(row, facts))
                .toList();
        boolean outdated = mapping.isPublished() && validation.hasCoverageGaps();
        PlanMappingValidationResponse liveValidation = mapping.isOpenDraft() ? PlanMappingValidationResponse.from(validation) : null;
        return new CurriculumPlanMappingResponse(mapping.getId(), mapping.getFromPlanId(), mapping.getToPlanId(),
                PlanMappingPlanResponse.from(fromPlan), PlanMappingPlanResponse.from(toPlan), mapping.getVersion(), mapping.getStatus(), mapping.getCreatedAt(), mapping.getPublishedById(),
                mapping.getPublishedAt(), mapping.getSubmittedById(), mapping.getSubmittedAt(), mapping.getReturnedById(),
                mapping.getReturnedAt(), mapping.getReturnedNotes(), items, liveValidation, mapping.getValidationSnapshot(), outdated);
    }
}
