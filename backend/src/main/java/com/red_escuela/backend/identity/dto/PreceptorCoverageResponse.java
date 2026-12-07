package com.red_escuela.backend.identity.dto;

import com.red_escuela.backend.identity.entity.PreceptorCoveragePhase;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public record PreceptorCoverageResponse(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Long id,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Long holderPersonId,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String holderName,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Long replacementPersonId,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String replacementName,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) LocalDate startsOn,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) LocalDate endsOn,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) PreceptorCoveragePhase phase,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) List<Long> subjectSectionIds,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) List<Long> courseSectionIds,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) List<Long> programCohortIds,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) List<PreceptorCoverageTargetSummary> subjectSections,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) List<PreceptorCoverageTargetSummary> courseSections,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) List<PreceptorCoverageTargetSummary> programCohorts,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Long createdBy,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) LocalDateTime createdAt,
        @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) LocalDateTime closedAt) {

    public static PreceptorCoverageResponse from(PreceptorCoverageResult result) {
        var coverage = result.coverage();
        return new PreceptorCoverageResponse(coverage.getId(), coverage.getHolderPersonId(), result.holderName(),
                coverage.getReplacementPersonId(), result.replacementName(), coverage.getStartsOn(), coverage.getEndsOn(),
                result.phase(), result.subjectSectionIds(), result.courseSectionIds(), result.programCohortIds(),
                result.subjectSections(), result.courseSections(), result.programCohorts(), coverage.getCreatedBy(), coverage.getCreatedAt(), coverage.getClosedAt());
    }
}
