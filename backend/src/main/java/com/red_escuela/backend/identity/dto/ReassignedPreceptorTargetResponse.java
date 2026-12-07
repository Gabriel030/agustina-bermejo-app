package com.red_escuela.backend.identity.dto;

import com.red_escuela.backend.identity.domain.PreceptorCoverageOutcome;
import com.red_escuela.backend.identity.events.PreceptorTargetKind;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

public record ReassignedPreceptorTargetResponse(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) PreceptorTargetKind kind,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Long targetId,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) PreceptorCoverageOutcome outcome,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) List<Long> replacedPersonIds) {
}
