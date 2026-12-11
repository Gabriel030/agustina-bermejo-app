package com.red_escuela.backend.evaluation.dto;

import com.red_escuela.backend.academicstructure.domain.InstructorRole;
import com.red_escuela.backend.academicstructure.domain.SectionKind;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

public record TeacherCurrentSectionRowResponse(
        SectionKind kind,
        Long sectionId,
        String subjectName,
        String sectionName,
        @Schema(nullable = true) String code,
        InstructorRole role,
        @Schema(nullable = true) String careerName,
        List<TeacherSectionSlotResponse> slots,
        @Schema(nullable = true) TeacherSectionNextClassResponse nextClass,
        int studentCount,
        int repeatingCount,
        TeacherSectionPendingResponse pending) {
}
