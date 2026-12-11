package com.red_escuela.backend.evaluation.dto;

import com.red_escuela.backend.evaluation.domain.TeacherSectionPendingKind;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDate;

public record TeacherSectionPendingResponse(
        TeacherSectionPendingKind kind,
        @Schema(nullable = true) LocalDate date,
        @Schema(nullable = true) Integer count,
        @Schema(nullable = true) String assessmentName) {
}
