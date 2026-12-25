package com.red_escuela.backend.academicstructure.dto;

import com.red_escuela.backend.academicstructure.entity.CurriculumPlan;
import com.red_escuela.backend.academicstructure.entity.CurriculumPlanStatus;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDate;

public record CurriculumPlanResponse(
        Long id,
        Long programId,
        Integer versionNumber,
        String name,
        CurriculumPlanStatus status,
        LocalDate validFrom,
        @Schema(nullable = true) LocalDate validUntil,
        @Schema(nullable = true) LocalDate graduationDeadline,
        @Schema(nullable = true) Integer totalYears,
        boolean usesCredits,
        Integer totalCreditsRequired,
        @Schema(nullable = true) Integer totalHoursRequired,
        boolean locked,
        int enrolledStudentCount,
        int subjectCount,
        @Schema(nullable = true) CurriculumPlanResolutionSummary resolution) {

    public static CurriculumPlanResponse from(CurriculumPlan plan, int enrolledStudentCount,
        int subjectCount) {
        return new CurriculumPlanResponse(plan.getId(), plan.getProgram().getId(), plan.getVersionNumber(),
                plan.getName(), plan.getStatus(), plan.getValidFrom(), plan.getValidUntil(),
                plan.getGraduationDeadline(), plan.getTotalYears(), plan.isUsesCredits(), plan.getTotalCreditsRequired(),
                plan.getTotalHoursRequired(), !plan.isDraft() && enrolledStudentCount > 0, enrolledStudentCount,
                subjectCount, plan.getResolution() == null ? null : CurriculumPlanResolutionSummary.from(plan.getResolution()));
    }
}
