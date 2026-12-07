package com.red_escuela.backend.identity.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.List;

public record CreatePreceptorCoverageRequest(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) @NotNull Long holderPersonId,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) @NotNull Long replacementPersonId,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) @NotNull LocalDate startsOn,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) @NotNull LocalDate endsOn,
        @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) @Size(max = 200) List<@NotNull Long> subjectSectionIds,
        @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) @Size(max = 200) List<@NotNull Long> courseSectionIds,
        @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) @Size(max = 200) List<@NotNull Long> programCohortIds) {
}
