package com.red_escuela.backend.enrollment.dto;

import com.red_escuela.backend.enrollment.entity.ProspectLossReason;
import com.red_escuela.backend.enrollment.entity.ProspectSource;
import com.red_escuela.backend.enrollment.entity.ProspectStage;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

public record ChangeProspectFollowUpRequest(
        @NotNull ProspectStage stage,
        @Schema(nullable = true, requiredMode = Schema.RequiredMode.NOT_REQUIRED) ProspectSource source,
        @Schema(nullable = true, requiredMode = Schema.RequiredMode.NOT_REQUIRED) Long assignedPersonId,
        @Schema(nullable = true, requiredMode = Schema.RequiredMode.NOT_REQUIRED) ProspectLossReason lossReason,
        @NotNull Long version) {
}
