package com.red_escuela.backend.academicstructure.dto;

import com.red_escuela.backend.academicstructure.domain.planmapping.PlanMappingStatus;
import com.red_escuela.backend.academicstructure.entity.CurriculumPlanMapping;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDateTime;

public record CurriculumPlanMappingSummaryResponse(Long id, Long fromPlanId, Long toPlanId, int version,
                                                   PlanMappingStatus status, LocalDateTime createdAt,
                                                   @Schema(nullable = true) LocalDateTime publishedAt) {

    public static CurriculumPlanMappingSummaryResponse from(CurriculumPlanMapping mapping) {
        return new CurriculumPlanMappingSummaryResponse(mapping.getId(), mapping.getFromPlanId(), mapping.getToPlanId(),
                mapping.getVersion(), mapping.getStatus(), mapping.getCreatedAt(), mapping.getPublishedAt());
    }
}
