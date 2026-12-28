package com.red_escuela.backend.academicstructure.dto;

import com.red_escuela.backend.academicstructure.domain.planmapping.CurriculumPlanPrecheck;
import com.red_escuela.backend.academicstructure.domain.planmapping.PlanCredits;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

public record CurriculumPlanPrecheckResponse(
        Long planId,
        @Schema(nullable = true) Long previousPlanId,
        boolean totalsDefined,
        boolean usesCredits,
        @Schema(nullable = true) Integer requiredCredits,
        int availableCredits,
        int missingCredits,
        boolean blocked,
        List<PrecheckWarningResponse> warnings) {

    public static CurriculumPlanPrecheckResponse from(Long planId, Long previousPlanId, CurriculumPlanPrecheck precheck) {
        PlanCredits credits = precheck.credits();
        return new CurriculumPlanPrecheckResponse(planId, previousPlanId, credits.totalsDefined(), credits.usesCredits(), credits.requiredCredits(),
                credits.availableCredits(), credits.missingCredits(), precheck.blocked(),
                precheck.warnings().stream().map(PrecheckWarningResponse::from).toList());
    }
}
