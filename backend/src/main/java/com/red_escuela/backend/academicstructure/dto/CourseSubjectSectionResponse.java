package com.red_escuela.backend.academicstructure.dto;

import com.red_escuela.backend.academicstructure.entity.CourseSubjectSection;
import com.red_escuela.backend.academicstructure.domain.SectionShift;
import com.red_escuela.backend.shared.domain.Percentage;
import io.swagger.v3.oas.annotations.media.Schema;

public record CourseSubjectSectionResponse(
        Long id, String name, Long courseSubjectId, Long termId,
        String schedule, Integer capacity, String status, Percentage maxAbsencePercent,
        SectionShift shift, String code, String description,
        @Schema(nullable = true, requiredMode = Schema.RequiredMode.NOT_REQUIRED) Long gradingRuleSetId,
        @Schema(nullable = true, requiredMode = Schema.RequiredMode.NOT_REQUIRED) Long effectiveGradingRuleSetId,
        @Schema(nullable = true, requiredMode = Schema.RequiredMode.NOT_REQUIRED) Long academicOfferingCycleId) {

    public static CourseSubjectSectionResponse from(CourseSubjectSection section) {
        return new CourseSubjectSectionResponse(
                section.getId(), section.getName(), section.getCourseSubject().getId(), section.getTerm().getId(),
                section.getSchedule(), section.getCapacity(),
                section.getStatus() == null ? null : section.getStatus().name(),
                section.getMaxAbsenceRate(),
                section.getShift(), section.getCode(), section.getDescription(),
                section.getGradingRuleSetId(), section.effectiveGradingRuleSetId(),
                section.getAcademicOfferingCycle() == null ? null : section.getAcademicOfferingCycle().getId());
    }
}
