package com.red_escuela.backend.academicstructure.dto;

import com.red_escuela.backend.academicstructure.entity.AcademicResolution;
import com.red_escuela.backend.academicstructure.entity.CurriculumPlan;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.Optional;

public record PlanMappingPlanResponse(Long id, String name, int versionNumber,
                                      @Schema(nullable = true) String resolutionNumber) {

    public static PlanMappingPlanResponse from(CurriculumPlan plan) {
        String resolutionNumber = Optional.ofNullable(plan.getResolution()).map(AcademicResolution::getNumber).orElse(null);
        return new PlanMappingPlanResponse(plan.getId(), plan.getName(), plan.getVersionNumber(), resolutionNumber);
    }
}
