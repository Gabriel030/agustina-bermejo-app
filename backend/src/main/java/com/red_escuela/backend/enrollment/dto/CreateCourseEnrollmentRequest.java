package com.red_escuela.backend.enrollment.dto;

import jakarta.validation.constraints.NotNull;

import java.util.Map;

public record CreateCourseEnrollmentRequest(
        @NotNull Long courseId,
        Map<Long, Long> sectionOverrides,
        Long academicOfferingCycleId) {

    public CreateCourseEnrollmentRequest(Long courseId, Map<Long, Long> sectionOverrides) {
        this(courseId, sectionOverrides, null);
    }

    public CreateCourseEnrollmentRequest forEdition(Long editionId) {
        return new CreateCourseEnrollmentRequest(courseId, sectionOverrides, editionId);
    }
}
