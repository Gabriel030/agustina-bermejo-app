package com.red_escuela.backend.academicstructure.dto;

import com.red_escuela.backend.academicstructure.api.SectionSlotView;
import com.red_escuela.backend.academicstructure.entity.SubjectSection;
import com.red_escuela.backend.academicstructure.domain.SectionShift;
import com.red_escuela.backend.shared.domain.Percentage;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

public record SubjectSectionResponse(
        Long id, String name, Long subjectId, String subjectName, Long termId,
        String schedule, Integer capacity, String status, Percentage maxAbsencePercent,
        SectionShift shift, String code, String description,
        List<SectionSlotView> slots,
        @Schema(nullable = true, requiredMode = Schema.RequiredMode.NOT_REQUIRED) Long gradingRuleSetId,
        @Schema(nullable = true, requiredMode = Schema.RequiredMode.NOT_REQUIRED) Long effectiveGradingRuleSetId) {

    public static SubjectSectionResponse from(SubjectSection section, List<SectionSlotView> slots) {
        return new SubjectSectionResponse(
                section.getId(), section.getName(), section.getSubject().getId(), section.getSubject().getName(),
                section.getTerm().getId(), section.getSchedule(), section.getCapacity(),
                section.getStatus() == null ? null : section.getStatus().name(),
                section.getMaxAbsenceRate(),
                section.getShift(), section.getCode(), section.getDescription(),
                List.copyOf(slots), section.getGradingRuleSetId(), section.effectiveGradingRuleSetId());
    }
}
