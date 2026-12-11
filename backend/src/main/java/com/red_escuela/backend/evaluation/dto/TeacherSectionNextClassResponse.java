package com.red_escuela.backend.evaluation.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDate;

public record TeacherSectionNextClassResponse(
        LocalDate date, String startTime, @Schema(nullable = true) String assessmentLabel) {
}
