package com.red_escuela.backend.evaluation.dto;

import com.red_escuela.backend.academicstructure.domain.SectionKind;
import com.red_escuela.backend.evaluation.domain.TeacherHistoryClosureStatus;
import io.swagger.v3.oas.annotations.media.Schema;

public record TeacherHistorySectionRowResponse(
        SectionKind kind,
        Long sectionId,
        String subjectName,
        String sectionName,
        @Schema(nullable = true) String code,
        String termName,
        int studentCount,
        @Schema(nullable = true) TeacherHistoryResultResponse result,
        TeacherHistoryClosureStatus closureStatus) {
}
