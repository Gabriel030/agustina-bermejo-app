package com.red_escuela.backend.academicstructure.dto;

import com.red_escuela.backend.academicstructure.entity.CurriculumPlan;
import com.red_escuela.backend.academicstructure.entity.CurriculumPlanStatus;

public record AcademicResolutionPlanSummary(Long planId, Long programId, String programName, Integer versionNumber,
                                            CurriculumPlanStatus status) {
    public static AcademicResolutionPlanSummary from(CurriculumPlan plan) {
        return new AcademicResolutionPlanSummary(plan.getId(), plan.getProgram().getId(), plan.getProgram().getName(),
                plan.getVersionNumber(), plan.getStatus());
    }
}
