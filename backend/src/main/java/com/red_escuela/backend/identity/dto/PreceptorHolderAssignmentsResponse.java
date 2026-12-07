package com.red_escuela.backend.identity.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

public record PreceptorHolderAssignmentsResponse(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) List<PreceptorCoverageTargetSummary> subjectSections,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) List<PreceptorCoverageTargetSummary> courseSections,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) List<PreceptorCoverageTargetSummary> programCohorts) {
}
