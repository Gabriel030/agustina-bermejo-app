package com.red_escuela.backend.evaluation.dto;

import com.red_escuela.backend.academicstructure.domain.SectionKind;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDate;

public record TeachingSectionProgressResponse(SectionKind kind, Long sectionId, int unpublishedGradeCount,
        @Schema(nullable = true) String unpublishedAssessmentName,
        @Schema(nullable = true) LocalDate lastUntakenClassDate,
        @Schema(nullable = true) TeachingSectionResultResponse result) {
}
