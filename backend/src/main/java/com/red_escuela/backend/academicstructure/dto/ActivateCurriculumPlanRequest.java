package com.red_escuela.backend.academicstructure.dto;

import com.red_escuela.backend.shared.validation.SelfValidatingRequest;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDate;

public record ActivateCurriculumPlanRequest(
        @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) LocalDate previousExpiresOn,
        @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) LocalDate previousGraduationDeadline) implements SelfValidatingRequest {

    public static ActivateCurriculumPlanRequest empty() {
        return new ActivateCurriculumPlanRequest(null, null);
    }
}
