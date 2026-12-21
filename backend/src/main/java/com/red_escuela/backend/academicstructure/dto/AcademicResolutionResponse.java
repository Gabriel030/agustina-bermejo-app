package com.red_escuela.backend.academicstructure.dto;

import com.red_escuela.backend.academicstructure.entity.AcademicResolution;
import com.red_escuela.backend.academicstructure.entity.AcademicResolutionStatus;
import com.red_escuela.backend.academicstructure.entity.CurriculumPlan;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;
import java.util.List;

public record AcademicResolutionResponse(
        Long id,
        String number,
        String issuer,
        LocalDate issuedOn,
        LocalDate effectiveFrom,
        boolean dataPending,
        AcademicResolutionStatus status,
        @Schema(nullable = true) String notes,
        @Schema(nullable = true) String transitionClause,
        @Schema(nullable = true) Long supersedesResolutionId,
        @Schema(nullable = true) Long rectifiesResolutionId,
        List<AcademicResolutionPlanSummary> plans) {

    public static AcademicResolutionResponse from(AcademicResolution resolution, List<CurriculumPlan> plans) {
        return new AcademicResolutionResponse(resolution.getId(), resolution.getNumber(), resolution.getIssuer(),
                resolution.getIssuedOn(), resolution.getEffectiveFrom(), resolution.isDataPending(),
                AcademicResolutionStatus.derivedFrom(plans.stream().map(CurriculumPlan::getStatus).toList()),
                resolution.getNotes(), resolution.getTransitionClause(), resolution.getSupersedesResolutionId(),
                resolution.getRectifiesResolutionId(), plans.stream().map(AcademicResolutionPlanSummary::from).toList());
    }
}
