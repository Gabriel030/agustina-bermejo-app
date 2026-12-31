package com.red_escuela.backend.academicstructure.dto;

import com.red_escuela.backend.academicstructure.entity.TeachingMode;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.time.LocalDate;
import java.time.LocalDateTime;

public record CreateAcademicOfferingCycleRequest(
        @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) Long programId,
        @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) Long courseId,
        @NotNull Long termId,
        @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) LocalDate startDate,
        @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) LocalDate endDate,
        @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) LocalDateTime registrationStart,
        @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) LocalDateTime registrationEnd,
        @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) TeachingMode teachingMode,
        @Positive @Max(10000) @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) Integer capacity
) {
    public CreateAcademicOfferingCycleRequest(Long programId, Long courseId, Long termId) {
        this(programId, courseId, termId, null, null, null, null, null, null);
    }

    public CreateAcademicOfferingCycleRequest(Long programId, Long courseId, Long termId, LocalDate startDate,
                                              LocalDate endDate, LocalDateTime registrationStart,
                                              LocalDateTime registrationEnd) {
        this(programId, courseId, termId, startDate, endDate, registrationStart, registrationEnd, null, null);
    }

    public boolean hasCoursePeriod() {
        return startDate != null || endDate != null || registrationStart != null || registrationEnd != null;
    }

    public boolean hasCourseSettings() {
        return teachingMode != null || capacity != null;
    }
}
