package com.red_escuela.backend.enrollment.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDate;

public record ProgramEnrollmentCohortSuggestionResponse(
        @Schema(nullable = true, requiredMode = Schema.RequiredMode.NOT_REQUIRED) String cohortCode,
        LocalDate enrollmentDate) {
}
