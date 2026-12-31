package com.red_escuela.backend.academicstructure.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;
import java.time.LocalDateTime;

public record CreateAcademicOfferingCycleRequest(
        @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) Long programId,
        @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) Long courseId,
        @NotNull Long termId,
        @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) LocalDate startDate,
        @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) LocalDate endDate,
        @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) LocalDateTime registrationStart,
        @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) LocalDateTime registrationEnd
) {
    public CreateAcademicOfferingCycleRequest(Long programId, Long courseId, Long termId) {
        this(programId, courseId, termId, null, null, null, null);
    }

    public boolean hasCoursePeriod() {
        return startDate != null || endDate != null || registrationStart != null || registrationEnd != null;
    }
}
