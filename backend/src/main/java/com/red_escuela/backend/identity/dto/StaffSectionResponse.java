package com.red_escuela.backend.identity.dto;

import com.red_escuela.backend.identity.events.PreceptorTargetKind;
import io.swagger.v3.oas.annotations.media.Schema;

public record StaffSectionResponse(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) StaffSectionAssignmentRole role,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) PreceptorTargetKind kind,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Long targetId,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String name,
        @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED, nullable = true) String context,
        @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED, nullable = true) String code) {
}
