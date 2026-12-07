package com.red_escuela.backend.identity.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;

public record ReassignPreceptorCoverageRequest(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) @NotNull Long preceptorId,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) @NotEmpty List<@NotNull @Valid PreceptorCoverageTargetRequest> targets) {
}
