package com.red_escuela.backend.identity.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

public record ReassignPreceptorCoverageResponse(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Long preceptorId,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) int reassignedCount,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) int alreadyAssignedCount,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) List<ReassignedPreceptorTargetResponse> items) {
}
