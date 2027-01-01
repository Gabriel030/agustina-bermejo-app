package com.red_escuela.backend.enrollment.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

import java.util.Map;

public record CreateCourseEnrollmentRequest(
        @NotNull Long courseId,
        Map<Long, Long> sectionOverrides,
        @Schema(nullable = true, requiredMode = Schema.RequiredMode.NOT_REQUIRED) Long academicOfferingCycleId) {

    public CreateCourseEnrollmentRequest(Long courseId, Map<Long, Long> sectionOverrides) {
        this(courseId, sectionOverrides, null);
    }

    public CreateCourseEnrollmentRequest forEdition(Long editionId) {
        return new CreateCourseEnrollmentRequest(courseId, sectionOverrides, editionId);
    }
}
