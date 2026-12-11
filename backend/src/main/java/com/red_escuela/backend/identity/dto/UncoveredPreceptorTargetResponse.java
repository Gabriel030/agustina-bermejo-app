package com.red_escuela.backend.identity.dto;

import com.red_escuela.backend.identity.domain.PreceptorCoverageStatus;
import com.red_escuela.backend.identity.events.PreceptorTargetKind;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

public record UncoveredPreceptorTargetResponse(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) PreceptorTargetKind kind,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Long targetId,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String name,
        @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) String code,
        @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) String context,
        @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) Integer studentCount,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) PreceptorCoverageStatus status,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) List<PreviousPreceptorHolderResponse> previousHolders) {
}
