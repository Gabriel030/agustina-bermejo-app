package com.red_escuela.backend.academicstructure.dto;

import com.red_escuela.backend.academicstructure.entity.AcademicResolution;

public record CurriculumPlanResolutionSummary(Long id, String number, String issuer, boolean dataPending) {
    public static CurriculumPlanResolutionSummary from(AcademicResolution resolution) {
        return new CurriculumPlanResolutionSummary(resolution.getId(), resolution.getNumber(), resolution.getIssuer(),
                resolution.isDataPending());
    }
}
