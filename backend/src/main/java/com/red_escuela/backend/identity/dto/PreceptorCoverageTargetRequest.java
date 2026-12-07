package com.red_escuela.backend.identity.dto;

import com.red_escuela.backend.identity.events.PreceptorTargetKind;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

public record PreceptorCoverageTargetRequest(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) @NotNull PreceptorTargetKind kind,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) @NotNull Long targetId) {
}
